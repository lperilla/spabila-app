import type { ChangeUserStatusCommand } from '../../command'
import type { ManagedUser } from '../../model'

export interface ChangeUserStatusUseCase {
  execute(command: ChangeUserStatusCommand): Promise<ManagedUser>
}
