package com.spabila.domain.notification.model;

/**
 * Ajustes globales del envío de correos, que fija el superadministrador.
 *
 * @param emailsEnabled interruptor general: apagado, no se encola ningún aviso (ni los de cuenta)
 * @param bookingsEnabled avisos de reservas
 * @param adminAlertsEnabled avisos a los gestores de solicitudes de acceso nuevas
 */
public record NotificationSettings(boolean emailsEnabled, boolean bookingsEnabled, boolean adminAlertsEnabled) {

    public static final NotificationSettings DEFAULTS = new NotificationSettings(true, true, true);
}
