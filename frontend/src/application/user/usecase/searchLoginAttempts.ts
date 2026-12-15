import type { SearchLoginAttemptsUseCase } from '@/domain/user/port/in/SearchLoginAttemptsUseCase'
import type { LoginAttemptPort } from '@/domain/user/port/out/LoginAttemptPort'

export const searchLoginAttemptsUseCase = (attempts: LoginAttemptPort): SearchLoginAttemptsUseCase => ({
  execute: (query) => attempts.search(query),
})
