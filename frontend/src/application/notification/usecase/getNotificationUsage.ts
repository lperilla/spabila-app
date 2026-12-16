import type { GetNotificationUsageUseCase } from '@/domain/notification/port/in/GetNotificationUsageUseCase'
import type { NotificationPort } from '@/domain/notification/port/out/NotificationPort'

export const getNotificationUsageUseCase = (notifications: NotificationPort): GetNotificationUsageUseCase => ({
  execute: () => notifications.getUsage(),
})
