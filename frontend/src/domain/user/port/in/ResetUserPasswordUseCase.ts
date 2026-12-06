import type { ResetUserPasswordCommand } from '../../command'

export interface ResetUserPasswordUseCase {
  /** Devuelve la contraseña temporal: es la única vez que se conoce. */
  execute(command: ResetUserPasswordCommand): Promise<string>
}
