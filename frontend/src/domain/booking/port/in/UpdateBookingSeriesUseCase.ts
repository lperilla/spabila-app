import type { UpdateBookingSeriesCommand } from '../../command'

export interface UpdateBookingSeriesUseCase {
  execute(command: UpdateBookingSeriesCommand): Promise<void>
}
