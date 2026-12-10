---
name: spabila-back-application
description: Módulo application de spabila: servicios de aplicación, uno por caso de uso, sin Spring. Úsala al implementar un *Service, orquestar puertos o escribir su test con Mockito.
---

# Módulo `application`

Depende solo de `domain`. Paquetes `com.spabila.application.<agregado>.usecase`.

## Reglas
1. Un `<Verbo><Objeto>Service implements <Verbo><Objeto>UseCase` por operación. Nada de `Manage*`, `*Facade` ni servicios con varias operaciones.
2. **Sin Spring ni anotaciones**; inyección por constructor. Se registra como `@Bean` en `bootstrap` (`<Agregado>UseCaseConfig`).
3. Solo **orquesta**: cargar por puertos → invocar el dominio → guardar. Las reglas viven en el dominio.
4. Autorización de negocio («solo el dueño cancela», «usuario activo») aquí o en el dominio, no en el controlador.
5. Operación + aviso en una sola transacción mediante `UnitOfWorkPort` (la bandeja de correo es parte de ella).
6. `Clock` inyectado; nunca `Instant.now()`/`LocalDate.now()`.
7. No importa adaptadores, JPA, Jackson ni HTTP.

## Test
Mockito sobre los puertos de salida y `Clock.fixed(...)`. Se prueban el flujo y los errores, no los getters. Un fallo de SMTP nunca debe romper la operación.

## Alta de un caso de uso
`<Verbo><Objeto>UseCase` en `domain.port.in` → `Service` aquí → `@Bean` en `bootstrap` → endpoint en `api-rest`. Ver `spabila-common-hexagonal-architecture`.
