import type { UpdateBookingSeriesStyleCommand } from '../../command'

export interface UpdateBookingSeriesStyleUseCase {
  execute(command: UpdateBookingSeriesStyleCommand): Promise<void>
}
