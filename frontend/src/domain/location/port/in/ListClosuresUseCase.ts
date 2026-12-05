import type { Closure } from '../../model'

export interface ListClosuresUseCase {
  execute(locationId: number): Promise<readonly Closure[]>
}
