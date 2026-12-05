import type { CreateSpaceCommand } from '../../command'
import type { ManagedSpace } from '../../model'

export interface CreateSpaceUseCase {
  execute(command: CreateSpaceCommand): Promise<ManagedSpace>
}
