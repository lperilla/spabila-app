import type { GetNotificationSettingsUseCase } from '@/domain/notification/port/in/GetNotificationSettingsUseCase'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'

export const getNotificationSettingsUseCase = (notifications: NotificationPort): GetNotificationSettingsUseCase => ({
  execute: () => notifications.getSettings(),
})
