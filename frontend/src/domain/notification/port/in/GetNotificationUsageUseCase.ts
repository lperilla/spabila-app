import type { NotificationUsage } from '../../model'

export interface GetNotificationUsageUseCase {
  execute(): Promise<NotificationUsage>
}
