import type { ResetUserPasswordUseCase } from '@/domain/user/port/in/ResetUserPasswordUseCase'
import type { UserPort } from '@/domain/user/port/out/UserPort'

export const resetUserPasswordUseCase = (users: UserPort): ResetUserPasswordUseCase => ({
  execute: (command) => users.resetPassword(command),
})
