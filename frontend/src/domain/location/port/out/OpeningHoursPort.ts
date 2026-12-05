import type { Slot } from '../../../shared/time'
import type { ReplaceOpeningHoursCommand } from '../../command'

export interface OpeningHoursPort {
  get(locationId: number): Promise<readonly Slot[]>
  replace(command: ReplaceOpeningHoursCommand): Promise<readonly Slot[]>
}
