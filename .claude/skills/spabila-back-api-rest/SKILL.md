---
name: spabila-back-api-rest
description: Implementación del adaptador de entrada api-rest de spabila: controladores, DTOs, seguridad web, filtros y ApiExceptionHandler. Úsala al implementar un endpoint cuyo contrato ya está definido (ver spabila-back-api-contract).
---

# Módulo `api-rest`

Adaptador de entrada. Depende de `domain`, Web MVC, Security y Validation. **No** depende de `persistence-*` ni de otro adaptador. Paquetes `com.spabila.api.rest` y `.security`; clases de paquete privado siempre que sea posible.

## Esta skill implementa; el diseño del endpoint lo fija `spabila-back-api-contract` (api-first)
Primero el contrato, después el controlador.

## Controladores (`<Contexto>Controller`)
Solo: validar la forma (Bean Validation) → construir el comando → llamar a un `*UseCase` → mapear la respuesta. Inyectan **interfaces de caso de uso**, nunca servicios concretos ni puertos de salida. Sin reglas de negocio.

## Errores
`ApiExceptionHandler` traduce `DomainException` (y derivadas) a `ProblemDetail` con el `code`. Código nuevo ⇒ traducirlo ahí. El dominio y `application` no conocen HTTP.

## Seguridad web
`SecurityConfig` (sesión + CSRF por cookie), roles, `ActiveUserFilter` y `AppPrincipal`. La autorización de negocio no va aquí. `/api/auth/me` lee del dominio, no de la sesión. Respuestas con secretos (contraseña temporal): `Cache-Control: no-store`.

## Pruebas
`@WebMvcTest` por controlador, casos de uso con `@MockitoBean`, seguridad real (`@SecurityImport`): 401/403, CSRF, sesión, `ProblemDetail` con `code`, validación. Las reglas de negocio no se prueban aquí.

Ver también: `spabila-back-springboot`.
