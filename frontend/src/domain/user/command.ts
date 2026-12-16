import type { UserRole, UserStatus } from './model'

export interface ListUsersQuery {
  /** Sin estado = todos. */
  readonly status?: UserStatus
}

export interface ChangeUserStatusCommand {
  readonly userId: number
  readonly status: UserStatus
}

export interface DeleteUserCommand {
  readonly userId: number
}

export interface ResetUserPasswordCommand {
  readonly userId: number
}

export interface AuthenticateUserCommand {
  readonly email: string
  readonly password: string
}

export interface RegisterUserCommand {
  readonly email: string
  readonly fullName: string
  readonly password: string
  /** Resultado del captcha del navegador; solo hace falta si el servidor tiene captcha. */
  readonly captchaToken?: string
}

export interface UpdateProfileCommand {
  readonly fullName: string
  readonly phone?: string
  readonly jobTitle?: string
}

export interface ChangePasswordCommand {
  readonly currentPassword: string
  readonly newPassword: string
}

export interface SetProfilePhotoCommand {
  /** Imagen ya preparada (JPEG, PNG o WebP). El servidor la vuelve a comprobar. */
  readonly photo: Blob
}

/** Rol que se puede asignar: nunca el de superadministrador. */
export interface ChangeUserRoleCommand {
  readonly userId: number
  readonly role: 'ADMIN' | 'USER'
}

export type LoginAttemptLock = 'ALL' | 'LOCKED' | 'NOT_LOCKED'

export type LoginAttemptSort = 'LAST_FAILURE' | 'EMAIL' | 'FAILURES' | 'LOCKED_UNTIL'

/** Filtros de los intentos de acceso fallidos. `from` (incluido) y `to` (excluido) acotan el último fallo. */
export interface LoginAttemptCriteria {
  /** Correo exacto (para actuar sobre uno solo). */
  readonly email?: string
  /** Texto dentro del correo. */
  readonly text: string
  readonly lock: LoginAttemptLock
  readonly minFailures: number | null
  readonly from: Date | null
  readonly to: Date | null
}

export interface SearchLoginAttemptsQuery extends LoginAttemptCriteria {
  readonly sort: LoginAttemptSort
  readonly descending: boolean
  readonly page: number
  readonly size: number
}

/** Borra todo lo que cumple los filtros, sin paginar. */
export type DeleteLoginAttemptsCommand = LoginAttemptCriteria
