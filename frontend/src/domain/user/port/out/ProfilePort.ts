import type { ChangePasswordCommand, SetProfilePhotoCommand, UpdateProfileCommand } from '../../command'
import type { UserProfile } from '../../model'

/** Perfil de la persona con la sesión abierta. */
export interface ProfilePort {
  get(): Promise<UserProfile>
  update(command: UpdateProfileCommand): Promise<UserProfile>
  changePassword(command: ChangePasswordCommand): Promise<void>
  setPhoto(command: SetProfilePhotoCommand): Promise<UserProfile>
  removePhoto(): Promise<UserProfile>
}
