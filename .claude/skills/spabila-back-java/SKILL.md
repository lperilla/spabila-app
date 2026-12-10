---
name: spabila-back-java
description: Convenciones de Java 17 en spabila (records, inmutabilidad, Optional, tiempo con Clock, logs, qué no usar de Java 21+). Úsala al escribir o revisar cualquier clase Java del backend.
---

# Java en spabila

## Versión
- Java **17** (`maven.compiler.release` 17). Permitido: `record`, `sealed`, bloques de texto, `switch` con expresiones, `instanceof` con patrón.
- **Prohibido**: pattern matching en `switch`, record patterns, `SequencedCollection`, virtual threads y cualquier API de Java 21+. Nada de preview. No subir de versión sin permiso.
- Sin Lombok (en el dominio, nunca).

## Estilo
- Inmutabilidad por defecto: campos `final`, `List.copyOf` / `toList()` al guardar o devolver colecciones.
- Invariantes validadas en el constructor canónico de los `record`.
- `Optional` solo como retorno de búsquedas (`findById`); nunca parámetro ni campo. Nunca `null` en colecciones.
- Sin `catch` genéricos que oculten errores; sin `System.out`. Logs SLF4J **sin** correos, contraseñas ni motivos de reserva.
- Visibilidad de paquete para adaptadores y configuración siempre que sea posible.
- Sin código muerto, ni comentado, ni `TODO` sin dueño. Comentarios en español; identificadores en inglés.

## Tiempo
- `Instant` y `Clock` inyectado. Nunca `Instant.now()` ni `LocalDate.now()` en dominio o aplicación.
- Zona horaria solo en los bordes (presentación y horario del sitio).

## Errores
Excepciones propias (`DomainException`, `NotFoundException`, `RuleViolationException`, `AffectsBookingsException`) con `code()`. No usar `HttpStatus` ni `ResponseStatusException` fuera de `api-rest`.

Ver también: `spabila-back-domain`, `spabila-back-springboot`.
