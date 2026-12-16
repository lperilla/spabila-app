import type { UpdateNotificationPreferencesUseCase } from '@/domain/notification/port/in/UpdateNotificationPreferencesUseCase'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'

export const updateNotificationPreferencesUseCase = (notifications: NotificationPort): UpdateNotificationPreferencesUseCase => ({
  execute: (preferences) => notifications.updatePreferences(preferences),
})
