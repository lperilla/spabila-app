import type { AuthenticateUserCommand } from '../../command'
import type { CurrentUser } from '../../model'

export interface AuthenticateUserUseCase {
  execute(command: AuthenticateUserCommand): Promise<CurrentUser>
}
