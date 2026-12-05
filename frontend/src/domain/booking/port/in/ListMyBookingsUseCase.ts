import type { MyBooking } from '../../model'

export interface ListMyBookingsUseCase {
  execute(): Promise<readonly MyBooking[]>
}
