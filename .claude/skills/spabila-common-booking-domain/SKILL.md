---
name: spabila-common-booking-domain
description: Reglas de negocio de spabila: reservas, solapes, horarios y cierres, reservas recurrentes, zona horaria, política de contraseñas y gestión de cuentas. Úsala al implementar o cambiar cualquier regla de reservas, series, cierres, usuarios o contraseñas.
---

# Reglas de negocio de spabila

Dónde se implementan: `spabila-back-domain`. Esta skill recoge **qué** dicen las reglas.

## Reservas
- No se solapan en un mismo espacio (dominio **y** restricción `booking_no_overlap`).
- Solo dentro del horario del sitio y fuera de cierres (`LocationSchedule.violation`, `LOCATION_CLOSED`). Huecos de 30 minutos (`TimeSlot`), duración mínima, siempre en futuro.
- Modificar (`UpdateBooking`): solo reservas que aún no empezaron; en una serie solo cambia esa ocurrencia. Una reserva en curso solo se finaliza o amplía.
- «Mis reservas»: `BookingSearchCriteria` valida (`INVALID_SEARCH`, 422); filtros y paginación en el servidor.
- Las reservas ajenas muestran tramo, nombre, motivo, color y emoji, nunca el correo.

## Series recurrentes
- `RecurrencePattern` (record inmutable): cada N semanas, uno o varios días (L–D), misma hora **local** del lugar; fin por `until` u `occurrences`. Mínimo 2, máximo 52 (`INVALID_RECURRENCE`). Semanas de lunes a domingo.
- Atómicas (todo o nada), unidas por `series_id`. Cancelar una ocurrencia o «esta y las siguientes».
- Cálculo en el dominio; la UI solo previsualiza. Cambiar `RecurrencePattern.java` **y** `recurrence.ts` a la vez (mismas fechas, incluido el cambio de hora).
- Fuera del MVP: recurrencia diaria/mensual/anual y excepciones dentro de una serie. No implementar sin pedirlo.

## Cierres
- Puntuales: un único tramo continuo de fecha-hora a fecha-hora.
- Semanales (`RecurringClosure`): franja local + días + rango opcional; crear uno que choque con reservas futuras falla con `AffectsBookingsException`. Cambiar `RecurringClosure.java` **y** `availability.ts`.

## Cuentas y contraseñas
- Registro + aprobación del administrador; un usuario inactivo no opera.
- `PasswordPolicy`: 10 caracteres a 72 **bytes** UTF-8, mayúscula, minúscula, número y especial (los espacios no cuentan); sin contraseñas comunes ni datos personales. Códigos `PASSWORD_TOO_SHORT|TOO_LONG|WEAK|TOO_COMMON|CONTAINS_PERSONAL_DATA` (422). Cambiar `PasswordPolicy.java` **y** `passwordPolicy.ts`.
- Administrador: no actúa sobre su cuenta (`CANNOT_CHANGE_SELF`) ni sobre otro administrador (`ADMIN_PROTECTED`). Eliminar borra cuenta, foto y todas sus reservas en una transacción. Restablecer: la contraseña temporal solo viaja en la respuesta.

## Tiempo
`Clock` inyectado; `Instant` en el núcleo; zona horaria solo en los bordes.
