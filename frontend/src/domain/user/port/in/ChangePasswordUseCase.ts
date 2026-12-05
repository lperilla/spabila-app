import type { ChangePasswordCommand } from '../../command'

export interface ChangePasswordUseCase {
  execute(command: ChangePasswordCommand): Promise<void>
}
