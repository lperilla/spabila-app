import type { SearchMyBookingsQuery } from '../../command'
import type { MyBooking, Page } from '../../model'

export interface SearchMyBookingsUseCase {
  execute(query: SearchMyBookingsQuery): Promise<Page<MyBooking>>
}
