import type { ChangeUserStatusUseCase } from '@/domain/user/port/in/ChangeUserStatusUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const changeUserStatusUseCase = (users: UserPort): ChangeUserStatusUseCase => ({
  execute: (command) => users.changeStatus(command),
})
