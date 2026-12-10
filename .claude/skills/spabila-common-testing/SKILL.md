---
name: spabila-common-testing
description: Estrategia de pruebas de spabila (JUnit 5, Mockito, AssertJ, @WebMvcTest, PostgreSQL real, Vitest, e2e, lint de capas). Úsala al escribir, ejecutar o decidir qué pruebas añadir tras un cambio.
---

# Pruebas en spabila

Cada regla nueva lleva test en el dominio; cada bug corregido, un test que lo reproduzca.

## Backend
| Capa | Cómo |
|---|---|
| `domain` | JUnit 5 + AssertJ, sin Spring ni mocks (los records se comparan por valor) |
| `application` | Mockito sobre puertos y `Clock.fixed(...)`; se prueban flujo y errores, no getters |
| `persistence-postgres` | `@SpringBootTest` contra PostgreSQL real (`spabila_test`, la crea `TestDatabase`; se niega a tocar bases que no acaben en `_test`), `@RequiresPostgres`; sin servidor se omiten. Sin H2 ni Testcontainers |
| `api-rest` | `@WebMvcTest` por controlador, casos de uso con `@MockitoBean`, **seguridad real** (`@SecurityImport`): 401/403, CSRF, `ProblemDetail` con `code`, validación. Sin reglas de negocio aquí |

Con el backend de desarrollo en marcha: `cd backend && mvn -o -pl persistence-postgres,api-rest -am test` (nunca `verify`/`package` de `bootstrap`).

## Frontend
- `npm test` (Vitest): dominio y aplicación sin DOM y con reloj fijo; adaptadores HTTP con `HttpClient` simulado (rutas, cuerpos, privacidad del calendario); `architecture.test.ts`.
- `npm run lint`: fronteras de capas.
- `npm run test:e2e`: solo con `SPABILA_E2E_URL`, `SPABILA_E2E_EMAIL` y `SPABILA_E2E_PASSWORD`, y solo contra una base de desarrollo.

## Cierre de tarea
Ejecutar `mvn verify` y/o `npm run build`, `npm run lint`, `npm test`, e informar **qué se comprobó y qué no**.
