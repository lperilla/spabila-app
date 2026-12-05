import type { Slot } from '../shared/time'

export interface CreateLocationCommand {
  readonly name: string
  readonly description: string
  readonly address: string
  readonly timezone: string
}

export interface UpdateLocationCommand extends CreateLocationCommand {
  readonly locationId: number
}

export interface ReplaceOpeningHoursCommand {
  readonly locationId: number
  readonly slots: readonly Slot[]
}

export interface AddClosureCommand {
  readonly locationId: number
  readonly start: Date
  readonly end: Date
  readonly reason?: string
}

export interface RemoveClosureCommand {
  readonly locationId: number
  readonly closureId: number
}
