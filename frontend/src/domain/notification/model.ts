/**
 * Preferencias de correo de la persona. Los avisos de cuenta y seguridad no se pueden desactivar; por defecto no se
 * avisa de lo que uno hace él mismo (mismas reglas que `NotificationPolicy.java`).
 */
export interface NotificationPreferences {
  /** Avisos de lo que la propia persona hace: crear o cambiar su reserva, editar su perfil. */
  readonly notifyOwnActions: boolean
  /** Avisos de sus reservas cuando las cambia otra persona (un gestor). */
  readonly notifyBookings: boolean
  /** Adjuntar la invitación de calendario a los avisos de reservas. */
  readonly attachInvite: boolean
  /** Avisos de solicitudes de acceso nuevas (solo los reciben los gestores). */
  readonly notifyAdminAlerts: boolean
}

/** Ajustes globales del envío de correos, que fija el superadministrador. */
export interface NotificationSettings {
  /** Interruptor general: apagado no se envía ningún correo (tampoco los de cuenta). */
  readonly emailsEnabled: boolean
  readonly bookingsEnabled: boolean
  readonly adminAlertsEnabled: boolean
}

/** Correos enviados en las últimas 24 horas y en los últimos 14 días (lo que conserva la bandeja). */
export interface NotificationUsage {
  readonly sentLast24Hours: number
  readonly sentLast14Days: number
}
