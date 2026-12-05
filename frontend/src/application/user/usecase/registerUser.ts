import type { RegisterUserUseCase } from '@/domain/user/port/in/RegisterUserUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const registerUserUseCase = (users: UserPort): RegisterUserUseCase => ({
  execute: (command) => users.register(command),
})
