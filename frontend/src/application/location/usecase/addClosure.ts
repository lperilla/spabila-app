import type { AddClosureUseCase } from '@/domain/location/port/in/AddClosureUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const addClosureUseCase = (closures: ClosurePort): AddClosureUseCase => ({
  execute: (command) => closures.add(command),
})
