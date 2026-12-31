import type { SearchBookingsQuery } from '../../command'
import type { Page, UpcomingBooking } from '../../model'

export interface SearchBookingsUseCase {
  execute(query: SearchBookingsQuery): Promise<Page<UpcomingBooking>>
}
