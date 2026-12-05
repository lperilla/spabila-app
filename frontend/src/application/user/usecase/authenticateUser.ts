import type { AuthenticateUserUseCase } from '@/domain/user/port/in/AuthenticateUserUseCase'
import type { SessionPort } from '@/domain/user/port/out/SessionPort'

export const authenticateUserUseCase = (session: SessionPort): AuthenticateUserUseCase => ({
  execute: (command) => session.login(command),
})
