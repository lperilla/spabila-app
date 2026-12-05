export interface CreateSpaceCommand {
  readonly locationId: number
  readonly name: string
  readonly description: string
  readonly capacity: number
  readonly minBookingMinutes: number
}

export interface UpdateSpaceCommand extends CreateSpaceCommand {
  readonly spaceId: number
}
