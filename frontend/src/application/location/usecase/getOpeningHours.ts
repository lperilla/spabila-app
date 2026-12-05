import type { GetOpeningHoursUseCase } from '@/domain/location/port/in/GetOpeningHoursUseCase'
import type { OpeningHoursPort } from '@/domain/location/port/out/OpeningHoursPort'

export const getOpeningHoursUseCase = (hours: OpeningHoursPort): GetOpeningHoursUseCase => ({
  execute: (locationId) => hours.get(locationId),
})
