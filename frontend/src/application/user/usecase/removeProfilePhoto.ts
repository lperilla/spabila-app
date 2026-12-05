import type { RemoveProfilePhotoUseCase } from '@/domain/user/port/in/RemoveProfilePhotoUseCase'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'

export const removeProfilePhotoUseCase = (profile: ProfilePort): RemoveProfilePhotoUseCase => ({
  execute: () => profile.removePhoto(),
})
