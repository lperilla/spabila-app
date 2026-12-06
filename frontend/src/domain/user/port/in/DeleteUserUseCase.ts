import type { DeleteUserCommand } from '../../command'

export interface DeleteUserUseCase {
  /** Borra la cuenta y todas sus reservas. */
  execute(command: DeleteUserCommand): Promise<void>
}
