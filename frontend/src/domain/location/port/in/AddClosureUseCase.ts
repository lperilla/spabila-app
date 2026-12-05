import type { AddClosureCommand } from '../../command'
import type { Closure } from '../../model'

export interface AddClosureUseCase {
  execute(command: AddClosureCommand): Promise<Closure>
}
