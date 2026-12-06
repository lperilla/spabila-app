import type { RemoveRecurringClosureCommand } from '../../command'

export interface RemoveRecurringClosureUseCase {
  execute(command: RemoveRecurringClosureCommand): Promise<void>
}
