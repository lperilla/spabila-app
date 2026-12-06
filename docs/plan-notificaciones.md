# Sistema de notificaciones por correo (con invitación de calendario)

> **Estado: implementado.** Este documento es el plan de diseño aprobado; la descripción vigente del funcionamiento está en `CLAUDE.md` («Notificaciones por correo») y la configuración en `README.md`.
> Cambios respecto al plan: la bandeja guarda los datos y la invitación en una sola columna `payload` (JSON, sin columna `invite`); se añadieron los avisos `PASSWORD_RESET_BY_ADMIN` y `ACCOUNT_DELETED` (el de restablecimiento no incluye la contraseña temporal); la invitación de las series lleva un evento por reserva. Pendiente de comprobar con Gmail y Outlook reales: la tarjeta de invitación de las series y la cancelación.

## Context
Hoy spabila no avisa de nada: quien pide acceso no sabe cuándo se aprueba, y una reserva no deja rastro fuera de la app. Se añade el envío de correos para los hechos importantes y, en las reservas, una invitación de calendario (`.ics`) que la persona puede añadir a Gmail, Outlook o Apple Calendar, y que se **cancela** sola del calendario cuando se cancela la reserva.

Decisiones del usuario: envío por **SMTP configurable** y **bandeja de salida en PostgreSQL** (el aviso se guarda con la operación y se envía con reintentos).
Supuestos que se aplican salvo que se corrijan al revisar el plan: solo correo, **sin preferencias por usuario** (se envían siempre); sin campana dentro de la app; recordatorios antes de la reserva **fuera de esta primera entrega**.

## Qué se avisa y a quién
| Hecho | Destinatario | Invitación `.ics` |
|---|---|---|
| Cuenta creada (solicitud recibida, pendiente de aprobación) | La persona | No |
| Solicitud nueva pendiente | Administradores activos | No |
| Cuenta aprobada / rechazada / bloqueada / reactivada | La persona | No |
| Contraseña cambiada («si no fuiste tú, avisa a quien administra») | La persona | No |
| Datos del perfil actualizados (sin repetir los valores) | La persona | No |
| Reserva creada | Dueño | `REQUEST` |
| Serie recurrente creada (**un solo correo**, no uno por reserva) | Dueño | `REQUEST`, un evento por reserva en el mismo `.ics` |
| Reserva modificada, finalizada antes o ampliada | Dueño | `REQUEST` con versión mayor (el calendario se actualiza) |
| Reserva cancelada (por el dueño o por un administrador, indicándolo) | Dueño | `CANCEL` |
| Una o varias ocurrencias de una serie canceladas («solo esta» o «esta y las siguientes») | Dueño | **Un solo correo**; su `.ics` lleva un `CANCEL` por ocurrencia cancelada (1 si es solo una, 7 si son siete) |

Regla general: **un correo por operación**, nunca uno por ocurrencia. Una serie de 10 crea 1 correo con 10 eventos; cancelarla entera, 1 correo con 10 cancelaciones.

No se avisa del cambio de foto (ruido). Los cierres y la desactivación de salas hoy **se bloquean** si afectan a reservas, así que no generan cancelaciones. Otros avisos posibles para una segunda fase: recordatorio 24 h antes, aviso al administrador de reservas canceladas a última hora, resumen semanal.

## Invitación de calendario (iCalendar, RFC 5545)
- Un `VEVENT` por reserva con `UID = booking-<id>@<dominio>`, estable, para que Gmail/Outlook sepan qué actualizar o borrar.
- `METHOD:REQUEST` al crear o cambiar; `METHOD:CANCEL` con el mismo `UID`, `STATUS:CANCELLED` y `SEQUENCE` mayor al cancelar.
- `SEQUENCE` derivado de los segundos desde 2026-01-01 en el momento del cambio: crece siempre y no obliga a añadir una columna ni toca `Booking`.
- Horas en UTC (`...Z`); en la descripción, la hora local del lugar. `LOCATION` = sala y lugar, `SUMMARY` = «Sala · Lugar», `DESCRIPTION` con el motivo (solo lo ve su dueño).
- `ORGANIZER` es la dirección de envío; `ATTENDEE` la persona, ya aceptada. Serie: un evento por reserva (cada una es una reserva normal), todas en un único `.ics`.
- El correo lleva el `.ics` **dos veces**: como parte `text/calendar; method=REQUEST` dentro de `multipart/alternative` (así Gmail y Outlook muestran la invitación) y como adjunto `reserva.ics` (para Apple y para guardarlo).
- Escritura correcta del formato: saltos `CRLF`, plegado a 75 octetos, escape de `, ; \` y saltos de línea. Sin librerías nuevas: clase pequeña probada con tests.
- **Series, riesgo y alternativa:** con varios eventos en un `.ics`, importar el adjunto funciona en los tres clientes, pero la tarjeta de invitación dentro del correo puede mostrar solo el primero. Se empieza así porque cada ocurrencia es una reserva independiente y cancelar una sola es trivial. Si en la prueba con Gmail/Outlook reales molesta, la alternativa es un único evento con `RRULE` semanal (un `UID` por serie): los clientes lo tratan muy bien, pero cancelar una ocurrencia exige `EXDATE` y reenviar la serie con versión mayor.
- **Riesgo conocido:** el comportamiento exacto de los botones de respuesta y de la cancelación depende de cada cliente. Lo que no puedo probar aquí (Gmail y Outlook reales) lo pruebas tú con el entorno de desarrollo; si Outlook pide responder a la invitación, la alternativa es `METHOD:PUBLISH` en la creación.

## Arquitectura (hexagonal, un caso de uso por operación)
**Dominio** (`domain.notification`): `Notification(type, destinatario, datos, invitación opcional)` y `CalendarInvite(method, uid, sequence, start, end, summary, location, description)`, como `record`s inmutables. Puertos de salida:
- `NotificationPort.enqueue(Notification)`: deja el aviso en la bandeja.
- `NotificationOutboxPort`: `claimDue(limit)`, `markSent`, `markFailed(backoff)`, `purgeSentBefore`.
- `EmailSenderPort.send(OutgoingEmail)`.
- `UnitOfWorkPort.execute(Supplier)`: para guardar la operación y su aviso **en una sola transacción** (sin Spring en `application`).

**Aplicación:** los servicios que emiten avisos (`RegisterUser`, `ChangeUserStatus`, `ChangePassword`, `UpdateProfile`, `CreateBooking`, `CreateRecurringBooking`, `UpdateBooking`, `FinishBooking`, `ExtendBooking`, `CancelBooking`, `CancelBookingSeries`) reciben `NotificationPort` y `UnitOfWorkPort`; el resto no cambia. Un nuevo caso de uso `DispatchPendingNotifications` (un servicio) toma lo vencido, envía, marca y purga.

**Adaptadores:**
- `persistence-postgres`: `PostgresNotificationAdapter` (encola), `PostgresNotificationOutboxAdapter` (`FOR UPDATE SKIP LOCKED`, reintentos con espera creciente 1, 5, 30 y 120 min, y `FAILED` tras 5 intentos) y `PostgresUnitOfWorkAdapter` (`TransactionTemplate`).
- **Módulo nuevo `mail-smtp`** (alta en los tres sitios de Maven): `SmtpEmailSenderAdapter` con `spring-boot-starter-mail`, que Boot ya gestiona (sin fijar versión); plantillas en español, HTML y texto, con los colores de spabila, escapando todo dato; y el escritor `.ics`. Separado el montaje del mensaje (`MimeMessage`) del envío, para probarlo sin servidor.
- `bootstrap`: `NotificationUseCaseConfig` y un `@Scheduled` cada 30 s que llama al caso de uso. Si no hay `SPABILA_MAIL_HOST`, no se envía nada y se avisa en el log al arrancar.

**Esquema** (`deployment/db/schema.sql`, y `ALTER`/`CREATE` en el README para bases existentes): tabla `notification_outbox(id, type, recipient_email, recipient_name, payload, invite, status PENDING|SENT|FAILED, attempts, next_attempt_at, last_error, created_at, sent_at)`, con índice por `status, next_attempt_at`.

## Configuración y despliegue
- Variables `SPABILA_MAIL_HOST`, `_PORT`, `_USER`, `_PASSWORD`, `_FROM`, `_STARTTLS` y `SPABILA_PUBLIC_URL` (enlace de los correos). En `.env.example` sin valores reales; en `compose.yaml` pasadas al backend.
- Desarrollo: **Mailpit** en `compose.dev.yaml` (SMTP 1025, bandeja web 8025), solo en local, para ver los correos y los `.ics` sin enviar nada.

## Privacidad y seguridad
- Los correos nunca llevan contraseñas ni enlaces mágicos; el de contraseña no incluye la nueva.
- El motivo de la reserva solo va al dueño; los avisos a administradores no lo llevan.
- La bandeja guarda correo y datos: los enviados se **purgan a los 14 días** (como las copias) y los fallidos se conservan para revisarlos. Se actualiza `Privacy.tsx`: qué correos se envían, que son técnicos (no publicidad) y la retención.
- Registro en SLF4J sin correos, sin motivos y sin contenido.
- La operación **nunca falla** porque el SMTP falle: el aviso queda en la bandeja y se reintenta.

## Pruebas
- Escritor `.ics`: `REQUEST` y `CANCEL`, `UID` estable, `SEQUENCE` creciente, UTC, escape, plegado y `CRLF`; un caso de serie con varios eventos.
- Montaje del correo: partes `multipart/alternative` y adjunto, HTML escapado, asunto y cuerpo por tipo.
- Servicios con Mockito: cada operación emite el aviso correcto (tipo, destinatario, invitación) y **no** lo emite si la operación falla; el administrador que cancela avisa al dueño; la solicitud nueva avisa a los administradores activos.
- `DispatchPendingNotifications`: éxito, fallo con espera, tope de intentos y purga.
- Persistencia contra PostgreSQL real: encolar, tomar con `SKIP LOCKED` (dos consumidores no toman lo mismo), reintento y purga.
- Frontend: sin cambios de lógica; solo el texto de privacidad. `npm run lint && npm test && npm run build`.
- Manual con Mailpit: registro → aviso al administrador; aprobar → correo; reserva → correo con `.ics`; modificar → `.ics` actualizado; cancelar → `.ics` de cancelación; serie → un correo con N eventos. Después, prueba en tu Gmail/Outlook reales con un SMTP de verdad.

## Orden de trabajo
1. Dominio, puertos y esquema (+ tests). 2. Escritor `.ics` y módulo `mail-smtp` con plantillas (+ tests). 3. Persistencia: bandeja, reintentos y `UnitOfWork` (+ tests contra PostgreSQL). 4. Caso de uso de envío y programador en `bootstrap`. 5. Emitir los avisos desde los servicios de usuario y reserva (+ tests). 6. Mailpit, variables y documentación (`README.md`, `CLAUDE.md`, privacidad). 7. Verificación completa con Mailpit.

## Fuera de alcance
Preferencias por usuario, campana dentro de la app, recordatorios programados, SMS o push, plantillas editables por el administrador, correos masivos y enlaces de recuperación de contraseña.
