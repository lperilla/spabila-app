import { describe, expect, it } from 'vitest'
import {
  clearFilters,
  DEFAULT_LOGIN_ATTEMPTS_FILTER,
  hasActiveFilters,
  toCriteria,
  toSearchQuery,
  withFilter,
  type LoginAttemptsFilter,
} from './loginAttempt'

const TZ = 'Europe/Madrid'
const filter = (change: Partial<LoginAttemptsFilter> = {}): LoginAttemptsFilter => ({ ...DEFAULT_LOGIN_ATTEMPTS_FILTER, ...change })

describe('filtros de intentos de acceso', () => {
  it('por defecto: sin filtros, último fallo descendente y página de 25', () => {
    const q = toSearchQuery(filter(), TZ)
    expect(q).toEqual({
      text: '',
      lock: 'ALL',
      minFailures: null,
      from: null,
      to: null,
      sort: 'LAST_FAILURE',
      descending: true,
      page: 0,
      size: 25,
    })
  })

  it('las fechas se interpretan en la zona dada y «hasta» incluye todo el día', () => {
    const q = toSearchQuery(filter({ fromDate: '2026-12-15', toDate: '2026-12-15' }), TZ)
    expect(q.from?.toISOString()).toBe('2026-12-14T23:00:00.000Z')
    expect(q.to?.toISOString()).toBe('2026-12-15T23:00:00.000Z')
  })

  it('el mínimo de fallos solo vale si es un número de 1 o más', () => {
    expect(toCriteria(filter({ minFailures: '3' }), TZ).minFailures).toBe(3)
    expect(toCriteria(filter({ minFailures: '0' }), TZ).minFailures).toBeNull()
    expect(toCriteria(filter({ minFailures: 'abc' }), TZ).minFailures).toBeNull()
    expect(toCriteria(filter({ minFailures: '' }), TZ).minFailures).toBeNull()
  })

  it('toCriteria no lleva página ni orden y recorta el texto', () => {
    const c = toCriteria(filter({ text: '  ana ', lock: 'LOCKED', page: 4 }), TZ)
    expect(c).toEqual({ text: 'ana', lock: 'LOCKED', minFailures: null, from: null, to: null })
  })

  it('hasActiveFilters distingue filtros de orden y tamaño', () => {
    expect(hasActiveFilters(filter())).toBe(false)
    expect(hasActiveFilters(filter({ sort: 'EMAIL', descending: false, size: 50 }))).toBe(false)
    expect(hasActiveFilters(filter({ text: 'a' }))).toBe(true)
    expect(hasActiveFilters(filter({ lock: 'LOCKED' }))).toBe(true)
    expect(hasActiveFilters(filter({ minFailures: '2' }))).toBe(true)
    expect(hasActiveFilters(filter({ minFailures: '0' }))).toBe(false)
    expect(hasActiveFilters(filter({ fromDate: '2026-12-01' }))).toBe(true)
  })

  it('un cambio de filtro vuelve a la primera página; limpiar conserva orden y tamaño', () => {
    expect(withFilter(filter({ page: 3 }), { lock: 'LOCKED' }).page).toBe(0)
    const cleared = clearFilters(filter({ text: 'a', lock: 'LOCKED', sort: 'FAILURES', descending: false, size: 50, page: 2 }))
    expect(cleared).toEqual({ ...DEFAULT_LOGIN_ATTEMPTS_FILTER, sort: 'FAILURES', descending: false, size: 50 })
  })
})
