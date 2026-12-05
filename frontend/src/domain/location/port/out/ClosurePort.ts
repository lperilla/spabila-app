import type { AddClosureCommand, RemoveClosureCommand } from '../../command'
import type { Closure } from '../../model'

export interface ClosurePort {
  list(locationId: number): Promise<readonly Closure[]>
  add(command: AddClosureCommand): Promise<Closure>
  remove(command: RemoveClosureCommand): Promise<void>
}
