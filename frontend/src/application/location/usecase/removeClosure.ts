import type { RemoveClosureUseCase } from '@/domain/location/port/in/RemoveClosureUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const removeClosureUseCase = (closures: ClosurePort): RemoveClosureUseCase => ({
  execute: (command) => closures.remove(command),
})
