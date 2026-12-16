import type { UpdateNotificationSettingsUseCase } from '@/domain/notification/port/in/UpdateNotificationSettingsUseCase'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'

export const updateNotificationSettingsUseCase = (notifications: NotificationPort): UpdateNotificationSettingsUseCase => ({
  execute: (settings) => notifications.updateSettings(settings),
})
