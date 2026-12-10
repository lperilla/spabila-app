---
name: spabila-common-hexagonal-architecture
description: Arquitectura hexagonal de spabila (backend y frontend): capas, dependencias permitidas, puertos, adaptadores y receta para añadir una funcionalidad. Úsala al crear un caso de uso, puerto, adaptador o módulo, o al revisar que no se rompen las fronteras.
---

# Arquitectura hexagonal de spabila

## Mapa
```text
domain  ← sin dependencias (ni Spring, JPA, Lombok, React)
application → domain
adaptadores (api-rest, persistence-postgres, password-bcrypt, mail-smtp) → solo domain
bootstrap → todos; único que une adaptadores con casos de uso
```
El frontend replica el esquema: `domain` → `application` → `adapters/in/ui` y `adapters/out/http-api` → `bootstrap/container.ts`.

| Backend | Frontend |
|---|---|
| `domain` | `src/domain/<agregado>/` |
| `application` | `src/application/<agregado>/usecase/` |
| `api-rest` | `src/adapters/in/ui/` |
| `persistence-postgres` | `src/adapters/out/http-api/` |
| `bootstrap` | `src/bootstrap/container.ts` |

`port.in` y `port.out` viven **los dos en `domain`**: el núcleo define los puertos y la tecnología los implementa.

## Reglas (no romperlas)
1. Un caso de uso = una operación = `execute`.
2. Puertos por capacidad (`BookingPort`), nunca por tecnología ni `*Repository`.
3. Los puertos hablan en tipos de dominio: nunca entidades, DTOs ni tipos de Spring.
4. Un adaptador, un puerto. Los adaptadores no dependen entre sí ni de `application`.
5. Las reglas viven en el dominio; los servicios solo orquestan; los adaptadores solo traducen.
6. Modelo inmutable; errores como excepciones de dominio con `code`, traducidas a HTTP solo en `api-rest`.
7. Reloj inyectado. La UI no importa adaptadores de salida ni casos de uso concretos.
8. Las fronteras del backend las impone Maven; las del frontend, carpetas + ESLint (`no-restricted-imports`), sin `eslint-disable`. ArchUnit está descartado: no proponerlo.

## Receta
1. **Contrato** de la API (`spabila-back-api-contract`).
2. **Dominio**: modelo/regla, comando, `*UseCase`, `*Port` si hace falta + test.
3. **Aplicación**: `*Service` + test con Mockito y `Clock.fixed`.
4. **Adaptador de salida**: `Postgres*Adapter`/mapper; actualizar `schema.sql` si cambia el esquema.
5. **Adaptador de entrada**: endpoint; traducir códigos nuevos en `ApiExceptionHandler`.
6. **Bootstrap**: `@Bean` en `<Agregado>UseCaseConfig`.
7. **Frontend**: puerto + caso de uso + método en `Http<Capacidad>Adapter` + hook/pantalla + cableado en `container.ts`.
8. `mvn verify`, `npm run build`, `npm run lint`, `npm test` en verde.

Si una petición obliga a romper una regla: **avisar y proponer la alternativa** antes de implementar.
