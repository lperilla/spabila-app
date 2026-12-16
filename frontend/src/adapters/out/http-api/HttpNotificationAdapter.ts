import type { NotificationPreferences, NotificationSettings, NotificationUsage } from '@/domain/notification/model'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'
import type { NotificationPreferencesDto, NotificationSettingsDto, NotificationUsageDto } from './dto'
import type { HttpClient } from './HttpClient'

const toPreferences = (d: NotificationPreferencesDto): NotificationPreferences => ({
  notifyOwnActions: d.notifyOwnActions,
  notifyBookings: d.notifyBookings,
  attachInvite: d.attachInvite,
  notifyAdminAlerts: d.notifyAdminAlerts,
})

const toSettings = (d: NotificationSettingsDto): NotificationSettings => ({
  emailsEnabled: d.emailsEnabled,
  bookingsEnabled: d.bookingsEnabled,
  adminAlertsEnabled: d.adminAlertsEnabled,
})

/** Adaptador de salida: `/api/profile/notifications` (cada persona) y `/api/admin/notifications` (superadministrador). */
export class HttpNotificationAdapter implements NotificationPort {
  constructor(private readonly http: HttpClient) {}

  async getPreferences(): Promise<NotificationPreferences> {
    return toPreferences(await this.http<NotificationPreferencesDto>('/api/profile/notifications'))
  }

  async updatePreferences(preferences: NotificationPreferences): Promise<NotificationPreferences> {
    return toPreferences(
      await this.http<NotificationPreferencesDto>('/api/profile/notifications', 'PUT', { ...preferences }),
    )
  }

  async getSettings(): Promise<NotificationSettings> {
    return toSettings(await this.http<NotificationSettingsDto>('/api/admin/notifications/settings'))
  }

  async updateSettings(settings: NotificationSettings): Promise<NotificationSettings> {
    return toSettings(
      await this.http<NotificationSettingsDto>('/api/admin/notifications/settings', 'PUT', { ...settings }),
    )
  }

  async getUsage(): Promise<NotificationUsage> {
    const d = await this.http<NotificationUsageDto>('/api/admin/notifications/usage')
    return { sentLast24Hours: d.sentLast24Hours, sentLast14Days: d.sentLast14Days }
  }
}
