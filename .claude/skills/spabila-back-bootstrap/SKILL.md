---
name: spabila-back-bootstrap
description: Módulo bootstrap de spabila: arranque Spring Boot, cableado de casos de uso (*UseCaseConfig), configuración, AdminSeeder y scheduler. Úsala al registrar un caso de uso nuevo, cambiar application.yml o el arranque.
---

# Módulo `bootstrap`

Único módulo que conoce a todos los demás y que produce el JAR (`spabila.jar`) con `spring-boot-maven-plugin`.

## Contenido (`com.spabila`, `com.spabila.config`)
- `ApplicationStarter` en el **paquete raíz** `com.spabila`, para que el escaneo alcance `api.rest` y `persistence.postgres`.
- `<Agregado>UseCaseConfig` (uno por agregado): un `@Bean` por caso de uso. Los `*Service` de `application` **no se escanean**: se registran a mano aquí.
- `CommonConfig` (`Clock`, etc.), `AdminSeeder`, `NotificationScheduler`, `application.yml`.

## Reglas
- Caso de uso nuevo ⇒ `@Bean` nuevo en el `UseCaseConfig` de su agregado.
- Es el único sitio donde se unen adaptadores y servicios. No poner lógica de negocio aquí.
- Secretos y credenciales por variables `SPABILA_*`; sin valores reales en el repositorio.
- `AdminSeeder`: la contraseña inicial (`SPABILA_ADMIN_PASSWORD`) cumple `PasswordPolicy`; si no, el arranque falla con el motivo (solo cuando el administrador aún no existe).
- `NotificationScheduler` cada 30 s llama a `DispatchPendingNotifications`.
- No tocar `ddl-auto: validate`.

## Verificación
No recompilar este módulo mientras el JAR de desarrollo corre; probar en otro puerto. Ver `spabila-back-maven`.
