import type { ListUsersQuery } from '../../command'
import type { ManagedUser } from '../../model'

export interface ListUsersUseCase {
  execute(query: ListUsersQuery): Promise<readonly ManagedUser[]>
}
