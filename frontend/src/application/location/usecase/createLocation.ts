import type { CreateLocationUseCase } from '@/domain/location/port/in/CreateLocationUseCase'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'

export const createLocationUseCase = (locations: LocationPort): CreateLocationUseCase => ({
  execute: (command) => locations.create(command),
})
