import type { UserProfile } from '../../model'

export interface GetMyProfileUseCase {
  execute(): Promise<UserProfile>
}
