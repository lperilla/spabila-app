import type { GetCurrentUserUseCase } from '@/domain/user/port/in/GetCurrentUserUseCase'
import type { SessionPort } from '@/domain/user/port/out/SessionPort'

export const getCurrentUserUseCase = (session: SessionPort): GetCurrentUserUseCase => ({
  execute: () => session.current(),
})
