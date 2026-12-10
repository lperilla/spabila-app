---
name: spabila-back-springboot
description: Uso de Spring Boot 3.5 en spabila (starters, jakarta, Jackson 2, Spring Security con sesión y CSRF, Bean Validation, ProblemDetail, JPA, scheduling). Úsala al configurar o usar cualquier pieza de Spring.
---

# Spring Boot en spabila

## Versión y paquetes
- Boot **3.5.x** es el techo. Starters de Boot 3: `-web`, `-security`, `-validation`, `-data-jpa`, `-mail`.
- Paquetes `jakarta.*` y Jackson 2 (`com.fasterxml.jackson`). No pasar a Boot 4 ni Jackson 3 sin permiso.

## Dónde se permite Spring
- Solo en adaptadores (`api-rest`, `persistence-postgres`, `mail-smtp`, `password-bcrypt`) y `bootstrap`.
- **Nunca** en `domain` ni `application`: sin anotaciones, sin tipos de Spring (`Page`, `Pageable`, `ResponseEntity`) en puertos.

## Piezas
- **Web MVC**: controladores solo traducen. Errores como `ProblemDetail` (RFC 9457) con el `code` de la excepción de dominio.
- **Security**: sesión + CSRF por cookie; roles y filtros (`ActiveUserFilter`, `AppPrincipal`) en `api-rest`. Hash con `spring-security-crypto` (BCrypt) tras `PasswordHasherPort`.
- **Validation**: Bean Validation solo para la *forma* de la petición; las reglas viven en el dominio.
- **Data JPA**: `ddl-auto: validate` (Hibernate no crea el esquema). `Specification` para consultas dinámicas.
- **Scheduling**: `NotificationScheduler` en `bootstrap` llama al caso de uso.
- **Configuración**: `application.yml` en `bootstrap`; secretos por variables `SPABILA_*`.

## Inyección y cableado
- Inyección por constructor, sin `@Autowired` en campos.
- `ApplicationStarter` en el paquete raíz `com.spabila` para que el escaneo alcance `api.rest` y `persistence.postgres`.
- Los servicios de `application` **no se escanean**: se registran como `@Bean` en `bootstrap` (`*UseCaseConfig`).

## Tests
`@WebMvcTest` con seguridad real (`@SecurityImport`) y `@MockitoBean`; `@SpringBootTest` solo contra PostgreSQL real.

Ver también: `spabila-back-api-rest`, `spabila-back-bootstrap`, `spabila-back-infrastructure`.
