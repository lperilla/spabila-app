import type { NotificationSettings } from '../../model'

export interface UpdateNotificationSettingsUseCase {
  execute(settings: NotificationSettings): Promise<NotificationSettings>
}
