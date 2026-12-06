import type { UserStatus } from './model'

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
