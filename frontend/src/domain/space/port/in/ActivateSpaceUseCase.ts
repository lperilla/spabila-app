import type { ManagedSpace } from '../../model'

export interface ActivateSpaceUseCase {
  execute(spaceId: number): Promise<ManagedSpace>
}
