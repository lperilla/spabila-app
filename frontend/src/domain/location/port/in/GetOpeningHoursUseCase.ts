import type { Slot } from '../../../shared/time'

export interface GetOpeningHoursUseCase {
  execute(locationId: number): Promise<readonly Slot[]>
}
