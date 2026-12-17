import type { UpdateBookingSeriesCommand } from '../../command'
import type { SeriesPreview } from '../../model'

export interface PreviewBookingSeriesUpdateUseCase {
  execute(command: UpdateBookingSeriesCommand): Promise<SeriesPreview>
}
