import type { NotificationPreferences } from '../../model'

export interface UpdateNotificationPreferencesUseCase {
  execute(preferences: NotificationPreferences): Promise<NotificationPreferences>
}
