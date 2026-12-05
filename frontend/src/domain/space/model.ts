/** Sala tal y como la gestiona un administrador (incluye si está activa). */
export interface ManagedSpace {
  readonly id: number
  readonly locationId: number
  readonly name: string
  readonly description?: string
  readonly capacity: number
  readonly minBookingMinutes: number
  readonly active: boolean
}
