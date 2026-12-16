---
name: spabila-back-api-contract
description: Diseño API-first de la API REST de spabila: definir y revisar el contrato (rutas, esquemas, códigos de error, paginación, privacidad, compatibilidad) antes de implementar controladores o frontend. Úsala al crear o cambiar cualquier endpoint.
---

# Diseño de la API (API-first)

El **contrato va primero**; `api-rest`, el adaptador HTTP del frontend (`dto.ts`) y los tests se derivan de él. Implementación del controlador: `spabila-back-api-rest`.

## Estado actual
No hay una especificación OpenAPI en el repositorio: el contrato vive hoy en los controladores y en `frontend/.../http-api/dto.ts`. Adoptar un fichero OpenAPI (o generar código/documentación con springdoc o un generador) implica **añadir dependencias o plugins: pedir permiso antes** y respetar el techo Boot 3.5 / Java 17. Mientras tanto, el contrato se redacta y se acuerda (en el PR o el chat) antes de escribir código.

## Flujo
1. Definir la operación: método, ruta, rol, petición, respuestas y errores.
2. Revisar compatibilidad (reglas abajo) y privacidad.
3. Acordar el contrato con el usuario si cambia algo existente.
4. Dominio y caso de uso (`spabila-back-domain`, `spabila-back-application`).
5. Controlador (`spabila-back-api-rest`) y adaptador HTTP del frontend (`dto.ts` refleja **exactamente** la respuesta; no inventar campos).
6. Tests de contrato: `@WebMvcTest` (estado, cuerpo, `code`) y adaptador HTTP del frontend con cliente simulado.

## Reglas de diseño
- **Estabilidad**: solo añadir campos u operaciones. No renombrar ni eliminar. Una petición antigua debe seguir funcionando (ej. `POST /api/bookings/recurring` con solo `occurrences`).
- **Recursos y verbos**: REST sobre `/api/...`; admin bajo `/api/admin/...`; lectura pública solo donde hace falta (`/api/site`).
- **Errores**: `ProblemDetail` (RFC 9457) con el `code` de la excepción de dominio. 422 para reglas de negocio, 401/403 para seguridad, 404 `NotFoundException`. Documentar cada `code` nuevo.
- **Paginación**: `{items, page, size, total}`; `page` desde 0, `size` por defecto 10, máximo 50.
- **Fechas**: instantes en ISO-8601 UTC; la zona del lugar se aplica en el cliente y en el dominio.
- **Privacidad (contrato)**: las proyecciones que ven otros usuarios nunca llevan correo (sí nombre, motivo, color y emoji de la reserva). Los secretos viajan solo en la respuesta que corresponde, con `Cache-Control: no-store`.
- **Validación**: la forma en el borde (Bean Validation); la regla en el dominio, que es la autoridad.
- **Idempotencia y atomicidad**: documentar si una operación es todo-o-nada (series).

## Checklist por endpoint
Ruta y verbo · rol/permiso · esquema de petición y respuesta · códigos de error · compatibilidad hacia atrás · privacidad · ejemplo · test de contrato.
