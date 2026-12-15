import type { DeleteLoginAttemptsUseCase } from '@/domain/user/port/in/DeleteLoginAttemptsUseCase'
import type { LoginAttemptPort } from '@/domain/user/port/out/LoginAttemptPort'

export const deleteLoginAttemptsUseCase = (attempts: LoginAttemptPort): DeleteLoginAttemptsUseCase => ({
  execute: (command) => attempts.delete(command),
})
