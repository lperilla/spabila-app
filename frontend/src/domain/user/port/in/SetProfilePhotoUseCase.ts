import type { SetProfilePhotoCommand } from '../../command'
import type { UserProfile } from '../../model'

export interface SetProfilePhotoUseCase {
  execute(command: SetProfilePhotoCommand): Promise<UserProfile>
}
