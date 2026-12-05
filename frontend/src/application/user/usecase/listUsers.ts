import type { ListUsersUseCase } from '@/domain/user/port/in/ListUsersUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const listUsersUseCase = (users: UserPort): ListUsersUseCase => ({
  execute: (query) => users.list(query),
})
