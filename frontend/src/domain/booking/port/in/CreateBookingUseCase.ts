import type { CreateBookingCommand } from '../../command'
import type { CreatedBooking } from '../../model'

export interface CreateBookingUseCase {
  execute(command: CreateBookingCommand): Promise<CreatedBooking>
}
