import type {
  ChangeUserRoleCommand,
  ChangeUserStatusCommand,
  DeleteUserCommand,
  ListUsersQuery,
  RegisterUserCommand,
  ResetUserPasswordCommand,
} from '@/domain/user/command'
import type { ManagedUser, Registration } from '@/domain/user/model'
import type { UserPort } from '@/domain/user/port/out/UserPort'
import type { ManagedUserDto, RegistrationDto, TemporaryPasswordDto } from './dto'
import type { HttpClient } from './HttpClient'

const toUser = (d: ManagedUserDto): ManagedUser => ({
  id: d.id,
  email: d.email,
  fullName: d.fullName,
  role: d.role,
  status: d.status,
})

/** Adaptador de salida: implementa `UserPort` contra `/api/admin/users`. */
export class HttpUserAdapter implements UserPort {
  constructor(private readonly http: HttpClient) {}

  async list(query: ListUsersQuery): Promise<readonly ManagedUser[]> {
    const status = query.status ? `?status=${query.status}` : ''
    return (await this.http<ManagedUserDto[]>(`/api/admin/users${status}`)).map(toUser)
  }

  async register(command: RegisterUserCommand): Promise<Registration> {
    const created = await this.http<RegistrationDto>('/api/auth/register', 'POST', {
      email: command.email,
      fullName: command.fullName,
      password: command.password,
      ...(command.captchaToken ? { captchaToken: command.captchaToken } : {}),
    })
    return { status: created.status }
  }

  async changeStatus(command: ChangeUserStatusCommand): Promise<ManagedUser> {
    return toUser(
      await this.http<ManagedUserDto>(`/api/admin/users/${command.userId}/status`, 'POST', { status: command.status }),
    )
  }

  async changeRole(command: ChangeUserRoleCommand): Promise<ManagedUser> {
    return toUser(await this.http<ManagedUserDto>(`/api/admin/users/${command.userId}/role`, 'POST', { role: command.role }))
  }

  async delete(command: DeleteUserCommand): Promise<void> {
    await this.http<null>(`/api/admin/users/${command.userId}`, 'DELETE')
  }

  async resetPassword(command: ResetUserPasswordCommand): Promise<string> {
    const reset = await this.http<TemporaryPasswordDto>(`/api/admin/users/${command.userId}/password-reset`, 'POST')
    return reset.temporaryPassword
  }
}
