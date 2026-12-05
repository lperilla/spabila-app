import type { UserStatus } from './model'

export interface ListUsersQuery {
  /** Sin estado = todos. */
  readonly status?: UserStatus
}

export interface ChangeUserStatusCommand {
  readonly userId: number
  readonly status: UserStatus
}

export interface AuthenticateUserCommand {
  readonly email: string
  readonly password: string
}

export interface RegisterUserCommand {
  readonly email: string
  readonly fullName: string
  readonly password: string
}
