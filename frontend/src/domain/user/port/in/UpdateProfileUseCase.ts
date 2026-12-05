import type { UpdateProfileCommand } from '../../command'
import type { UserProfile } from '../../model'

export interface UpdateProfileUseCase {
  execute(command: UpdateProfileCommand): Promise<UserProfile>
}
