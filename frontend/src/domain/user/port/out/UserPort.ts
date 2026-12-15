import type {
  ChangeUserRoleCommand,
  ChangeUserStatusCommand,
  DeleteUserCommand,
  ListUsersQuery,
  RegisterUserCommand,
  ResetUserPasswordCommand,
} from '../../command'
import type { ManagedUser, Registration } from '../../model'

export interface UserPort {
  list(query: ListUsersQuery): Promise<readonly ManagedUser[]>
  register(command: RegisterUserCommand): Promise<Registration>
  changeStatus(command: ChangeUserStatusCommand): Promise<ManagedUser>
  changeRole(command: ChangeUserRoleCommand): Promise<ManagedUser>
  delete(command: DeleteUserCommand): Promise<void>
  /** Devuelve la contraseña temporal generada por el servidor. */
  resetPassword(command: ResetUserPasswordCommand): Promise<string>
}
