import type { UpdateProfileUseCase } from '@/domain/user/port/in/UpdateProfileUseCase'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'

export const updateProfileUseCase = (profile: ProfilePort): UpdateProfileUseCase => ({
  execute: (command) => profile.update(command),
})
