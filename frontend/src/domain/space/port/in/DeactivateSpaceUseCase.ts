import type { ManagedSpace } from '../../model'

export interface DeactivateSpaceUseCase {
  execute(spaceId: number): Promise<ManagedSpace>
}
