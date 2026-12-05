import type { ListLocationsUseCase } from '@/domain/location/port/in/ListLocationsUseCase'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'

export const listLocationsUseCase = (locations: LocationPort): ListLocationsUseCase => ({
  execute: () => locations.list(),
})
