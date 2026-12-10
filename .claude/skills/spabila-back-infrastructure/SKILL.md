---
name: spabila-back-infrastructure
description: Adaptadores de salida de spabila (persistence-postgres, password-bcrypt, mail-smtp): un adaptador por puerto, mappers, JPA, esquema SQL, SMTP e .ics. Úsala al implementar un puerto de salida, cambiar el esquema o tocar correo o hashing.
---

# Adaptadores de salida (infraestructura)

Cada adaptador es **su propio módulo Maven** (`<capacidad>-<tecnología>`) que depende solo de `domain`. No hay un módulo `infrastructure` único; los adaptadores no se importan entre sí.

| Módulo | Contenido |
|---|---|
| `persistence-postgres` | `Postgres*Adapter`, `*Entity` (con `toDomain`), `*JpaRepository`, `BookingSpecifications` |
| `password-bcrypt` | `BcryptPasswordHasherAdapter` |
| `mail-smtp` | `SmtpEmailSenderAdapter`, `EmailTemplates`, `IcsWriter` |

## Reglas
1. **Un adaptador, un puerto** (`<Tecnología><Capacidad>Adapter`). Lógica técnica compartida → clase auxiliar que no es puerto.
2. Solo traducen: mapeo `Entity` ↔ dominio, consultas, transacciones técnicas. **Sin reglas de negocio**. Ninguna entidad JPA sale del módulo.
3. Visibilidad de paquete; `*Entity` y `*JpaRepository` son detalles, no puertos.
4. Paginación: devolver `PageResult` de dominio, nunca `Page`.

## Base de datos (parte del contrato)
- Cambios en `deployment/db/schema.sql` (y `seed.sql`), compatibles hacia atrás; `ddl-auto: validate`.
- Nunca romper `booking_no_overlap`. Imágenes en `bytea`, tablas aparte. Bandeja `notification_outbox` con `FOR UPDATE SKIP LOCKED`.
- Documentar el `ALTER`/`CREATE` para bases ya creadas.

## Correo
Sin `SPABILA_MAIL_HOST` y `SPABILA_MAIL_FROM` no se envía nada. `.ics` con `UID` `booking-<id>@spabila` y `SEQUENCE` creciente. Nunca la contraseña temporal en el correo.

## Pruebas
`@SpringBootTest` contra PostgreSQL real (`spabila_test`, `@RequiresPostgres`), sin H2 ni Testcontainers; las tablas se vacían antes de cada prueba.
