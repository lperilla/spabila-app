import type { AddRecurringClosureUseCase } from '@/domain/location/port/in/AddRecurringClosureUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const addRecurringClosureUseCase = (closures: ClosurePort): AddRecurringClosureUseCase => ({
  execute: (command) => closures.addRecurring(command),
})
