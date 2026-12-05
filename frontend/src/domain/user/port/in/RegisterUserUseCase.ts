import type { RegisterUserCommand } from '../../command'
import type { Registration } from '../../model'

export interface RegisterUserUseCase {
  execute(command: RegisterUserCommand): Promise<Registration>
}
