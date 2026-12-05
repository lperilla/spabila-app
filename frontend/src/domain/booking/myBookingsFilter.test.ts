import { describe, expect, it } from 'vitest'
import { isManageable } from './model'
import {
  clearFilters,
  DEFAULT_MY_BOOKINGS_FILTER as base,
  hasActiveFilters,
  pageRange,
  toSearchQuery,
  withFilter,
  withStatus,
} from './myBookingsFilter'

describe('toSearchQuery', () => {
  it('sin fechas no acota el inicio y traduce serie/suelta a booleano', () => {
    expect(toSearchQuery(base, 'Europe/Madrid')).toMatchObject({ from: null, to: null, recurring: null })
    expect(toSearchQuery({ ...base, recurring: 'series' }, 'UTC').recurring).toBe(true)
    expect(toSearchQuery({ ...base, recurring: 'single' }, 'UTC').recurring).toBe(false)
  })

  it('las fechas se leen en la zona del lugar y «hasta» incluye todo ese día', () => {
    const q = toSearchQuery({ ...base, fromDate: '2026-12-01', toDate: '2026-12-31' }, 'Europe/Madrid')
    expect(q.from?.toISOString()).toBe('2026-11-30T23:00:00.000Z')
    expect(q.to?.toISOString()).toBe('2026-12-31T23:00:00.000Z')
  })

  it('respeta el cambio de hora del día elegido', () => {
    const q = toSearchQuery({ ...base, fromDate: '2026-03-29', toDate: '2026-03-29' }, 'Europe/Madrid')
    expect(q.from?.toISOString()).toBe('2026-03-28T23:00:00.000Z')
    expect(q.to?.toISOString()).toBe('2026-03-29T22:00:00.000Z') // el día dura 23 h
  })

  it('recorta el texto', () => {
    expect(toSearchQuery({ ...base, text: '  coro ' }, 'UTC').text).toBe('coro')
  })
})

describe('estado de los filtros', () => {
  it('estado y orden no cuentan como filtros activos; el resto sí', () => {
    expect(hasActiveFilters({ ...base, status: 'PAST', newestFirst: true, size: 50 })).toBe(false)
    expect(hasActiveFilters({ ...base, spaceId: 3 })).toBe(true)
    expect(hasActiveFilters({ ...base, fromDate: '2026-12-01' })).toBe(true)
    expect(hasActiveFilters({ ...base, recurring: 'single' })).toBe(true)
    expect(hasActiveFilters({ ...base, text: '   ' })).toBe(false)
    expect(hasActiveFilters({ ...base, text: 'x' })).toBe(true)
  })

  it('cambiar un filtro o el estado vuelve a la primera página', () => {
    expect(withFilter({ ...base, page: 4 }, { spaceId: 2 })).toMatchObject({ spaceId: 2, page: 0 })
    expect(withStatus({ ...base, page: 4 }, 'PAST')).toMatchObject({ status: 'PAST', newestFirst: true, page: 0 })
    expect(withStatus({ ...base, newestFirst: true }, 'UPCOMING').newestFirst).toBe(false)
  })

  it('limpiar conserva estado, orden y tamaño de página', () => {
    const dirty = { ...base, status: 'CANCELLED' as const, newestFirst: true, size: 25, spaceId: 1, text: 'a', page: 3 }
    expect(clearFilters(dirty)).toEqual({ ...base, status: 'CANCELLED', newestFirst: true, size: 25 })
  })
})

describe('pageRange', () => {
  it('calcula el tramo mostrado y si hay página anterior o siguiente', () => {
    expect(pageRange({ page: 1, size: 10, total: 53, count: 10 })).toEqual({
      first: 11, last: 20, pages: 6, hasPrevious: true, hasNext: true,
    })
    expect(pageRange({ page: 5, size: 10, total: 53, count: 3 })).toMatchObject({ first: 51, last: 53, hasNext: false })
    expect(pageRange({ page: 0, size: 10, total: 0, count: 0 })).toMatchObject({ first: 0, last: 0, pages: 1, hasPrevious: false })
  })
})

describe('isManageable', () => {
  const now = new Date('2026-12-05T12:00:00Z')
  it('solo las confirmadas que no han terminado se gestionan (futuras o en curso)', () => {
    expect(isManageable({ status: 'CONFIRMED', end: '2026-12-05T13:00:00Z' }, now)).toBe(true)
    expect(isManageable({ status: 'CONFIRMED', end: '2026-12-05T12:00:00Z' }, now)).toBe(false)
    expect(isManageable({ status: 'CANCELLED', end: '2026-12-06T13:00:00Z' }, now)).toBe(false)
  })
})
