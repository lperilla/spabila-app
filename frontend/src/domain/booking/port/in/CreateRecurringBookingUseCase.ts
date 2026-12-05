import type { CreateRecurringBookingCommand } from '../../command'
import type { CreatedBooking } from '../../model'

export interface CreateRecurringBookingUseCase {
  execute(command: CreateRecurringBookingCommand): Promise<readonly CreatedBooking[]>
}
