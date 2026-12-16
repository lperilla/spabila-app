import type { GetNotificationPreferencesUseCase } from '@/domain/notification/port/in/GetNotificationPreferencesUseCase'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'

export const getNotificationPreferencesUseCase = (notifications: NotificationPort): GetNotificationPreferencesUseCase => ({
  execute: () => notifications.getPreferences(),
})
