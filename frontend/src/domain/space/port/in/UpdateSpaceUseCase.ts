import type { UpdateSpaceCommand } from '../../command'
import type { ManagedSpace } from '../../model'

export interface UpdateSpaceUseCase {
  execute(command: UpdateSpaceCommand): Promise<ManagedSpace>
}
