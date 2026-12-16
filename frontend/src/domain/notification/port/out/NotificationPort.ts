import type { NotificationPreferences, NotificationSettings, NotificationUsage } from '../../model'

/** Preferencias de cada persona y ajustes globales del envío de correos. */
export interface NotificationPort {
  getPreferences(): Promise<NotificationPreferences>
  updatePreferences(preferences: NotificationPreferences): Promise<NotificationPreferences>
  getSettings(): Promise<NotificationSettings>
  updateSettings(settings: NotificationSettings): Promise<NotificationSettings>
  getUsage(): Promise<NotificationUsage>
}
