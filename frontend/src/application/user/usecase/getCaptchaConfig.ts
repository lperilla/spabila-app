import type { GetCaptchaConfigUseCase } from '@/domain/user/port/in/GetCaptchaConfigUseCase'
import type { SessionPort } from '@/domain/user/port/out/SessionPort'

export const getCaptchaConfigUseCase = (session: SessionPort): GetCaptchaConfigUseCase => ({
  execute: () => session.captchaConfig(),
})
