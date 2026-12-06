import type {
  AddClosureCommand,
  AddRecurringClosureCommand,
  RemoveClosureCommand,
  RemoveRecurringClosureCommand,
} from '../../command'
import type { Closure, RecurringClosure } from '../../model'

export interface ClosurePort {
  list(locationId: number): Promise<readonly Closure[]>
  add(command: AddClosureCommand): Promise<Closure>
  remove(command: RemoveClosureCommand): Promise<void>
  listRecurring(locationId: number): Promise<readonly RecurringClosure[]>
  addRecurring(command: AddRecurringClosureCommand): Promise<RecurringClosure>
  removeRecurring(command: RemoveRecurringClosureCommand): Promise<void>
}
