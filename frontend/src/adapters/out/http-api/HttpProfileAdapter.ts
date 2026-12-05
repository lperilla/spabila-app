import type { ChangePasswordCommand, SetProfilePhotoCommand, UpdateProfileCommand } from '@/domain/user/command'
import type { UserProfile } from '@/domain/user/model'
import type { ProfilePort } from '@/domain/user/port/out/ProfilePort'
import type { ProfileDto } from './dto'
import type { HttpClient } from './HttpClient'
import { photoUrl } from './photoUrl'

const toProfile = (d: ProfileDto): UserProfile => ({
  id: d.id,
  email: d.email,
  fullName: d.fullName,
  phone: d.phone ?? undefined,
  jobTitle: d.jobTitle ?? undefined,
  role: d.role,
  photoUrl: photoUrl(d.id, d.hasPhoto, d.photoVersion),
})

/** Adaptador de salida: implementa `ProfilePort` contra `/api/profile`. */
export class HttpProfileAdapter implements ProfilePort {
  constructor(private readonly http: HttpClient) {}

  async get(): Promise<UserProfile> {
    return toProfile(await this.http<ProfileDto>('/api/profile'))
  }

  async update(command: UpdateProfileCommand): Promise<UserProfile> {
    return toProfile(
      await this.http<ProfileDto>('/api/profile', 'PUT', {
        fullName: command.fullName,
        phone: command.phone,
        jobTitle: command.jobTitle,
      }),
    )
  }

  async changePassword(command: ChangePasswordCommand): Promise<void> {
    await this.http<null>('/api/profile/password', 'PUT', {
      currentPassword: command.currentPassword,
      newPassword: command.newPassword,
    })
  }

  async setPhoto(command: SetProfilePhotoCommand): Promise<UserProfile> {
    const form = new FormData()
    form.append('file', command.photo, 'foto')
    return toProfile(await this.http<ProfileDto>('/api/profile/photo', 'PUT', form))
  }

  async removePhoto(): Promise<UserProfile> {
    return toProfile(await this.http<ProfileDto>('/api/profile/photo', 'DELETE'))
  }
}
