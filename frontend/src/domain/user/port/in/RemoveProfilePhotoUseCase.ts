import type { UserProfile } from '../../model'

export interface RemoveProfilePhotoUseCase {
  execute(): Promise<UserProfile>
}
