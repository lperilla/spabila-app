import type { ListClosuresUseCase } from '@/domain/location/port/in/ListClosuresUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const listClosuresUseCase = (closures: ClosurePort): ListClosuresUseCase => ({
  execute: (locationId) => closures.list(locationId),
})
