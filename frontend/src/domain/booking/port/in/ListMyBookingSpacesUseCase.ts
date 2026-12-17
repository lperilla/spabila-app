import type { ListMyBookingSpacesQuery } from '../../command'
import type { MyBookingSpace } from '../../model'

export interface ListMyBookingSpacesUseCase {
  execute(query: ListMyBookingSpacesQuery): Promise<readonly MyBookingSpace[]>
}
