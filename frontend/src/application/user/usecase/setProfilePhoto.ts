import type { SetProfilePhotoUseCase } from '@/domain/user/port/in/SetProfilePhotoUseCase'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'

export const setProfilePhotoUseCase = (profile: ProfilePort): SetProfilePhotoUseCase => ({
  execute: (command) => profile.setPhoto(command),
})
