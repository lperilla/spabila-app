import type { DeleteLoginAttemptsCommand, SearchLoginAttemptsQuery } from '../../command'
import type { LoginAttemptsPage } from '../../loginAttempt'

export interface LoginAttemptPort {
  search(query: SearchLoginAttemptsQuery): Promise<LoginAttemptsPage>
  /** Devuelve cuántos registros se borraron. */
  delete(command: DeleteLoginAttemptsCommand): Promise<number>
}
