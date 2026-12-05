import type { GetMyProfileUseCase } from '@/domain/user/port/in/GetMyProfileUseCase'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'

export const getMyProfileUseCase = (profile: ProfilePort): GetMyProfileUseCase => ({
  execute: () => profile.get(),
})
