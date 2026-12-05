import type { CurrentUser } from '../../model'

export interface GetCurrentUserUseCase {
  execute(): Promise<CurrentUser>
}
