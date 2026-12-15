import type { DeleteLoginAttemptsCommand } from '../../command'

export interface DeleteLoginAttemptsUseCase {
  /** Borra los registros que cumplen los filtros y devuelve cuántos eran. */
  execute(command: DeleteLoginAttemptsCommand): Promise<number>
}
