---
name: spabila-front-architecture
description: Escribir código del frontend de spabila (React 18, TypeScript estricto, Vite 6, Tailwind 4) respetando su arquitectura hexagonal y el lint de capas. Úsala al crear pantallas, hooks, casos de uso, puertos o adaptadores HTTP del frontend.
---

# Frontend de spabila

## Capas (`frontend/src`)
- `domain/<agregado>`: TypeScript puro (modelo, errores, `port/in`, `port/out`). Sin React, `fetch`, `window`, `document`, `localStorage` ni `new Date()`/`Date.now()` sin argumentos.
- `application/<agregado>/usecase`: un caso de uso por fichero, con **función fábrica** que recibe sus puertos. Sin estado global.
- `adapters/out/http-api`: único sitio con `fetch`, CSRF y URLs; `Http<Capacidad>Adapter` mapea DTO ↔ dominio y traduce `ProblemDetail` a errores por `code`.
- `adapters/in/ui`: React. No importa `adapters/out`, `application` ni `bootstrap/container`; recibe casos de uso con `useUseCases()`.
- `bootstrap/container.ts`: único que conoce adaptadores y casos de uso.
- Alias `@/` = `src/` para cruzar capas; importes relativos dentro de una carpeta.

## Reglas
- Reglas de negocio en `domain`; los componentes las invocan, no las reimplementan. La validación de formulario es ayuda: la autoridad es el backend.
- Reloj y zona horaria como dependencia; conversión de zona solo en `domain/shared/time.ts`.
- Un hook por **consulta** (`useCalendar`, `useMyBookings`…); las escrituras se invocan desde el manejador del evento. Componentes de `components/` sin lógica ni casos de uso.
- Los tipos de `dto.ts` reflejan exactamente la API; no inventar campos. Privacidad: el tipo de reserva ajena no tiene correo (sí motivo, color y emoji).
- TypeScript estricto, sin `any`; `readonly`/`as const` en el dominio. Efectos con `AbortController`. Sin librerías de estado, rutas o formularios sin pedirlo.
- No usar `Location` a secas (choca con el DOM). No crear `api.ts` ni llamar a `fetch` desde la UI.
- Nombres: `Managed*` (vistas de administración), `CatalogLocation`, `<Verbo><Objeto>Command`/`Query`.

## Comprobaciones
`cd frontend && npm run build && npm run lint && npm test`. Una violación de capas se corrige moviendo el código, **nunca** con `eslint-disable`.

## Réplicas con el backend
Si cambia la política de contraseñas, la recurrencia o los cierres semanales, cambiar **ambos lados** (`PasswordPolicy.java`/`passwordPolicy.ts`, `RecurrencePattern.java`/`recurrence.ts`, `RecurringClosure.java`/`availability.ts`).

Ver también: `spabila-common-hexagonal-architecture`, `spabila-front-accessibility-ux`.
