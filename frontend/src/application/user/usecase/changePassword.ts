import type { ChangePasswordUseCase } from '@/domain/user/port/in/ChangePasswordUseCase'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'

export const changePasswordUseCase = (profile: ProfilePort): ChangePasswordUseCase => ({
  execute: (command) => profile.changePassword(command),
})
