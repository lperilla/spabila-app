---
name: spabila-back-notifications
description: Notificaciones por correo de spabila: patrón outbox, SMTP, plantillas e invitaciones iCalendar (.ics). Úsala al añadir o cambiar un correo, el despachador, las invitaciones o el adaptador mail-smtp.
---

# Notificaciones por correo

## Diseño
- Dominio `domain.notification`; adaptador `mail-smtp` (`SmtpEmailSenderAdapter`, `EmailTemplates`, `IcsWriter`).
- **Un correo por operación**, nunca uno por ocurrencia: una serie de N reservas = un correo con N eventos.
- Los servicios guardan operación y aviso en **una transacción** (`UnitOfWorkPort`) en `notification_outbox`.
- `NotificationScheduler` (`bootstrap`) llama cada 30 s a `DispatchPendingNotifications`: envía con `FOR UPDATE SKIP LOCKED`, reintenta con espera 1/5/30/120 min, `FAILED` tras 5 intentos, purga lo enviado a los 14 días.
- Un fallo de SMTP **nunca** rompe la operación. Sin `SPABILA_MAIL_HOST` y `SPABILA_MAIL_FROM` no se envía nada.

## Contenido
- Cuentas (solicitud, aprobación, rechazo, bloqueo, reactivación, eliminación, aviso a administradores), cambio de contraseña (**nunca** con la temporal), perfil actualizado y reservas (creada, serie, modificada/finalizada/ampliada, cancelada).
- Invitaciones `.ics`: `REQUEST`, y `CANCEL` al cancelar; `UID` estable `booking-<id>@spabila`, `SEQUENCE` creciente.
- El motivo de la reserva solo va al dueño. Logs sin correos ni contenido.

## Desarrollo
- Mailpit en `compose.dev.yaml`, bandeja en `:8025`.
- Fuera de alcance: preferencias por usuario, campana en la app, recordatorios.
- Si cambian los correos, actualizar `Privacy.tsx`.
