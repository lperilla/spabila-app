import type { AddRecurringClosureCommand } from '../../command'
import type { RecurringClosure } from '../../model'

export interface AddRecurringClosureUseCase {
  execute(command: AddRecurringClosureCommand): Promise<RecurringClosure>
}
