import type { CreateLocationCommand } from '../../command'
import type { ManagedLocation } from '../../model'

export interface CreateLocationUseCase {
  execute(command: CreateLocationCommand): Promise<ManagedLocation>
}
