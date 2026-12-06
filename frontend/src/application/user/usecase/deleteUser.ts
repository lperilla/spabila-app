import type { DeleteUserUseCase } from '@/domain/user/port/in/DeleteUserUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const deleteUserUseCase = (users: UserPort): DeleteUserUseCase => ({
  execute: (command) => users.delete(command),
})
