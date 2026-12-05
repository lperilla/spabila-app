import type { LogoutUserUseCase } from '@/domain/user/port/in/LogoutUserUseCase'
import type { SessionPort } from '@/domain/user/port/out/SessionPort'

export const logoutUserUseCase = (session: SessionPort): LogoutUserUseCase => ({
  execute: () => session.logout(),
})
