import type { SearchLoginAttemptsQuery } from '../../command'
import type { LoginAttemptsPage } from '../../loginAttempt'

export interface SearchLoginAttemptsUseCase {
  /** Una página de los accesos con fallos, filtrada y ordenada. */
  execute(query: SearchLoginAttemptsQuery): Promise<LoginAttemptsPage>
}
