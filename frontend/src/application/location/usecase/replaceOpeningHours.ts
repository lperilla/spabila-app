import type { ReplaceOpeningHoursUseCase } from '@/domain/location/port/in/ReplaceOpeningHoursUseCase'
import type { OpeningHoursPort } from '@/domain/location/port/out/OpeningHoursPort'

export const replaceOpeningHoursUseCase = (hours: OpeningHoursPort): ReplaceOpeningHoursUseCase => ({
  execute: (command) => hours.replace(command),
})
