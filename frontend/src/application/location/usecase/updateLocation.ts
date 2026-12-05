import type { UpdateLocationUseCase } from '@/domain/location/port/in/UpdateLocationUseCase'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'

export const updateLocationUseCase = (locations: LocationPort): UpdateLocationUseCase => ({
  execute: (command) => locations.update(command),
})
