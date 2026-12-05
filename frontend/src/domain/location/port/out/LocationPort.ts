import type { CreateLocationCommand, UpdateLocationCommand } from '../../command'
import type { ManagedLocation } from '../../model'

export interface LocationPort {
  list(): Promise<readonly ManagedLocation[]>
  create(command: CreateLocationCommand): Promise<ManagedLocation>
  update(command: UpdateLocationCommand): Promise<ManagedLocation>
  setActive(locationId: number, active: boolean): Promise<ManagedLocation>
}
