import type { CreateRecurringBookingCommand } from '../../command'
import type { SeriesPreview } from '../../model'

export interface PreviewRecurringBookingUseCase {
  execute(command: CreateRecurringBookingCommand): Promise<SeriesPreview>
}
