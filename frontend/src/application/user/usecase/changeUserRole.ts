import type { ChangeUserRoleUseCase } from '@/domain/user/port/in/ChangeUserRoleUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const changeUserRoleUseCase = (users: UserPort): ChangeUserRoleUseCase => ({
  execute: (command) => users.changeRole(command),
})
