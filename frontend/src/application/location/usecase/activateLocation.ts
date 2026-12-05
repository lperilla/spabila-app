import type { ActivateLocationUseCase } from '@/domain/location/port/in/ActivateLocationUseCase'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'

export const activateLocationUseCase = (locations: LocationPort): ActivateLocationUseCase => ({
  execute: (locationId) => locations.setActive(locationId, true),
})
