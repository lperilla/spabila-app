import type { AuthenticateUserCommand } from '../../command'
import type { CaptchaConfig, CurrentUser } from '../../model'

/** Sesión de la persona que usa la aplicación. */
export interface SessionPort {
  /** Rechaza si no hay sesión abierta. */
  current(): Promise<CurrentUser>
  login(command: AuthenticateUserCommand): Promise<CurrentUser>
  logout(): Promise<void>
  /** Pública: el formulario de registro es anterior a la sesión. */
  captchaConfig(): Promise<CaptchaConfig>
}
