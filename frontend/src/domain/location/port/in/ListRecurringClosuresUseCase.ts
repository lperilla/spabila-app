import type { RecurringClosure } from '../../model'

export interface ListRecurringClosuresUseCase {
  execute(locationId: number): Promise<readonly RecurringClosure[]>
}
