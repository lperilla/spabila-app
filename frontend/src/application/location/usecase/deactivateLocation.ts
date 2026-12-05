import type { DeactivateLocationUseCase } from '@/domain/location/port/in/DeactivateLocationUseCase'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'

export const deactivateLocationUseCase = (locations: LocationPort): DeactivateLocationUseCase => ({
  execute: (locationId) => locations.setActive(locationId, false),
})
