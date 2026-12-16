package com.spabila.domain.notification.model;

/**
 * Qué correos opcionales quiere recibir una persona. Los de cuenta y seguridad (aprobación, bloqueo, contraseña…)
 * no se pueden desactivar. Por defecto no se avisa a nadie de lo que hace él mismo.
 *
 * @param notifyOwnActions avisos de lo que la propia persona hace (crear o cambiar su reserva, editar su perfil)
 * @param notifyBookings avisos de sus reservas cuando las cambia otra persona (un gestor)
 * @param attachInvite adjuntar la invitación de calendario a los avisos de reservas
 * @param notifyAdminAlerts avisos de solicitudes de acceso nuevas (solo los reciben los gestores)
 */
public record NotificationPreferences(boolean notifyOwnActions, boolean notifyBookings, boolean attachInvite,
                                      boolean notifyAdminAlerts) {

    /** Lo que tiene quien nunca ha tocado sus preferencias. */
    public static final NotificationPreferences DEFAULTS = new NotificationPreferences(false, true, true, true);
}
