import type { DeleteLoginAttemptsCommand, LoginAttemptCriteria, SearchLoginAttemptsQuery } from '@/domain/user/command'
import type { LoginAttempt, LoginAttemptsPage } from '@/domain/user/loginAttempt'
import type { LoginAttemptPort } from '@/domain/user/port/out/LoginAttemptPort'
import type { DeletedDto, LoginAttemptDto, LoginAttemptsPageDto } from './dto'
import type { HttpClient } from './HttpClient'

const BASE = '/api/admin/security/login-attempts'

const toAttempt = (d: LoginAttemptDto): LoginAttempt => ({
  email: d.email,
  failures: d.failures,
  lastFailureAt: new Date(d.lastFailureAt),
  lockedUntil: d.lockedUntil ? new Date(d.lockedUntil) : null,
  locked: d.locked,
})

function criteriaParams(c: LoginAttemptCriteria): URLSearchParams {
  const params = new URLSearchParams()
  if (c.email) params.set('email', c.email)
  if (c.text) params.set('q', c.text)
  if (c.lock !== 'ALL') params.set('lock', c.lock)
  if (c.minFailures !== null) params.set('minFailures', String(c.minFailures))
  if (c.from) params.set('from', c.from.toISOString())
  if (c.to) params.set('to', c.to.toISOString())
  return params
}

/** Adaptador de salida: implementa `LoginAttemptPort` contra `/api/admin/security/login-attempts`. */
export class HttpLoginAttemptAdapter implements LoginAttemptPort {
  constructor(private readonly http: HttpClient) {}

  async search(query: SearchLoginAttemptsQuery): Promise<LoginAttemptsPage> {
    const params = criteriaParams(query)
    params.set('sort', query.sort)
    params.set('dir', query.descending ? 'desc' : 'asc')
    params.set('page', String(query.page))
    params.set('size', String(query.size))
    const data = await this.http<LoginAttemptsPageDto>(`${BASE}?${params}`)
    return { items: data.items.map(toAttempt), page: data.page, size: data.size, total: data.total }
  }

  async delete(command: DeleteLoginAttemptsCommand): Promise<number> {
    const params = criteriaParams(command).toString()
    return (await this.http<DeletedDto>(params ? `${BASE}?${params}` : BASE, 'DELETE')).deleted
  }
}
