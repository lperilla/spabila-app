import type { ListRecurringClosuresUseCase } from '@/domain/location/port/in/ListRecurringClosuresUseCase'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'

export const listRecurringClosuresUseCase = (closures: ClosurePort): ListRecurringClosuresUseCase => ({
  execute: (locationId) => closures.listRecurring(locationId),
})
