import type { ReplaceOpeningHoursCommand } from '../../command'
import type { Slot } from '../../../shared/time'

export interface ReplaceOpeningHoursUseCase {
  execute(command: ReplaceOpeningHoursCommand): Promise<readonly Slot[]>
}
