import type { NotificationSettings } from '../../model'

export interface GetNotificationSettingsUseCase {
  execute(): Promise<NotificationSettings>
}
