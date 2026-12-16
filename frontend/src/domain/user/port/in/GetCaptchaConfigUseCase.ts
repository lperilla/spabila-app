import type { CaptchaConfig } from '../../model'

export interface GetCaptchaConfigUseCase {
  execute(): Promise<CaptchaConfig>
}
