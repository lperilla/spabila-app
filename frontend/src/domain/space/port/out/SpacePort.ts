import type { CreateSpaceCommand, UpdateSpaceCommand } from '../../command'
import type { ManagedSpace } from '../../model'

export interface SpacePort {
  list(): Promise<readonly ManagedSpace[]>
  create(command: CreateSpaceCommand): Promise<ManagedSpace>
  update(command: UpdateSpaceCommand): Promise<ManagedSpace>
  setActive(spaceId: number, active: boolean): Promise<ManagedSpace>
}
