---
name: spabila-back-domain
description: Módulo domain de spabila: modelo inmutable, reglas de negocio, excepciones con code, comandos, casos de uso (port.in) y puertos de salida (port.out). Úsala al añadir o cambiar modelo, reglas, comandos o puertos.
---

# Módulo `domain`

Núcleo del hexágono. **Solo JDK**: sin Spring, JPA, Jackson ni Lombok. Sin dependencias de producción en el POM.

## Paquetes (`com.spabila.domain...`)
`<agregado>.model`, `.command`, `.port.in`, `.port.out`, `.service`; `shared.error`, `shared.vo`. Agregados: `booking`, `location`, `space`, `user`, `availability`, `site`, `notification`.

## Reglas
1. **Las reglas viven aquí** (`Booking`, `BookingPolicy`, `LocationSchedule`, `RecurrencePattern`, `PasswordPolicy`, `User`…), nunca en controladores, servicios ni SQL.
2. **Modelo inmutable**: `record`s sin setters; un cambio de estado devuelve un objeto nuevo (`space.withActive(false)`). Invariantes en el constructor canónico.
3. Comandos y consultas: `record` con tipos de dominio o primitivos (`CreateBookingCommand`, `ListCalendarQuery`).
4. Casos de uso (`port.in`): `<Verbo><Objeto>UseCase` con **un único método** `execute`.
5. Puertos de salida (`port.out`): `<Capacidad>Port`, por capacidad y no por tecnología. Hablan en tipos de dominio; nunca entidades JPA, DTOs ni tipos de Spring (la página es `PageResult`).
6. Errores: `DomainException` y derivadas con `code()`. Sin `HttpStatus`.
7. Reloj inyectado (`Clock`); sin `now()` implícito.
8. Privacidad: la proyección de reservas ajenas no tiene correo (sí motivo, color y emoji).

## Réplicas con el frontend
Cambiar a la vez `PasswordPolicy.java`/`passwordPolicy.ts`, `RecurrencePattern.java`/`recurrence.ts`, `RecurringClosure.java`/`availability.ts`.

## Pruebas
JUnit 5 + AssertJ, sin Spring ni mocks. Cada regla nueva y cada bug llevan test. Las reglas de negocio concretas están en la skill `spabila-common-booking-domain`.
