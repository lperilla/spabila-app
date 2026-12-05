import type { UpcomingBooking } from '../../model'

export interface ListUpcomingBookingsUseCase {
  execute(): Promise<readonly UpcomingBooking[]>
}
