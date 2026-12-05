import type { UpdateLocationCommand } from '../../command'
import type { ManagedLocation } from '../../model'

export interface UpdateLocationUseCase {
  execute(command: UpdateLocationCommand): Promise<ManagedLocation>
}
