import type { RemoveClosureCommand } from '../../command'

export interface RemoveClosureUseCase {
  execute(command: RemoveClosureCommand): Promise<void>
}
