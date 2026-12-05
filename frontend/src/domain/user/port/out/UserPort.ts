import type { ChangeUserStatusCommand, ListUsersQuery, RegisterUserCommand } from '../../command'
import type { ManagedUser, Registration } from '../../model'

export interface UserPort {
  list(query: ListUsersQuery): Promise<readonly ManagedUser[]>
  register(command: RegisterUserCommand): Promise<Registration>
  changeStatus(command: ChangeUserStatusCommand): Promise<ManagedUser>
}
