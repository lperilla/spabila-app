import type { AuthenticateUserCommand } from '@/domain/user/command'
import type { CaptchaConfig, CurrentUser } from '@/domain/user/model'
import type { SessionPort } from '@/domain/user/port/out/SessionPort'
import type { CaptchaConfigDto, CurrentUserDto } from './dto'
import type { HttpClient } from './HttpClient'
import { photoUrl } from './photoUrl'

const toCurrentUser = (d: CurrentUserDto): CurrentUser => ({
  id: d.id,
  email: d.email,
  fullName: d.fullName,
  role: d.role,
  photoUrl: photoUrl(d.id, d.hasPhoto, d.photoVersion),
  mustChangePassword: d.mustChangePassword ?? false,
})

/** Adaptador de salida: implementa `SessionPort` contra `/api/auth`. */
export class HttpSessionAdapter implements SessionPort {
  constructor(private readonly http: HttpClient) {}

  async current(): Promise<CurrentUser> {
    return toCurrentUser(await this.http<CurrentUserDto>('/api/auth/me'))
  }

  async login(command: AuthenticateUserCommand): Promise<CurrentUser> {
    return toCurrentUser(
      await this.http<CurrentUserDto>('/api/auth/login', 'POST', { email: command.email, password: command.password }),
    )
  }

  async logout(): Promise<void> {
    await this.http<null>('/api/auth/logout', 'POST')
  }

  async captchaConfig(): Promise<CaptchaConfig> {
    const config = await this.http<CaptchaConfigDto>('/api/auth/captcha')
    return { siteKey: config.enabled && config.siteKey ? config.siteKey : null }
  }
}
