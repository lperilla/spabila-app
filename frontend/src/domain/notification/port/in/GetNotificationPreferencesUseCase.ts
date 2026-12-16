import type { NotificationPreferences } from '../../model'

export interface GetNotificationPreferencesUseCase {
  execute(): Promise<NotificationPreferences>
}
