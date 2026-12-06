import type { RemoveRecurringClosureUseCase } from '@/domain/location/port/in/RemoveRecurringClosureUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const removeRecurringClosureUseCase = (closures: ClosurePort): RemoveRecurringClosureUseCase => ({
  execute: (command) => closures.removeRecurring(command),
})
