import type { ListMyBookingSpacesQuery, SearchMyBookingsQuery } from './command'
import type { MyBookingsStatus } from './model'
import { dayRange } from '../shared/time'

/** Filtros de «Mis reservas» tal como los edita la persona: fechas de calendario (AAAA-MM-DD) y opciones simples. */
export interface MyBookingsFilter {
  readonly status: MyBookingsStatus
  readonly spaceId: number | null
  /** Primer día (incluido) en el que empiezan las reservas; vacío = sin límite. */
  readonly fromDate: string
  /** Último día (incluido); vacío = sin límite. */
  readonly toDate: string
  readonly recurring: 'all' | 'series' | 'single'
  readonly text: string
  readonly newestFirst: boolean
  readonly page: number
  readonly size: number
}

export const PAGE_SIZES = [10, 25, 50] as const

export const DEFAULT_MY_BOOKINGS_FILTER: MyBookingsFilter = {
  status: 'UPCOMING',
  spaceId: null,
  fromDate: '',
  toDate: '',
  recurring: 'all',
  text: '',
  newestFirst: false,
  page: 0,
  size: PAGE_SIZES[0],
}

/**
 * Convierte los filtros en la consulta: las fechas se interpretan en la zona horaria del lugar y «hasta» incluye
 * todo ese día.
 */
export function toSearchQuery(filter: MyBookingsFilter, timeZone: string): SearchMyBookingsQuery {
  return {
    status: filter.status,
    spaceId: filter.spaceId,
    from: filter.fromDate ? dayRange(filter.fromDate, timeZone).from : null,
    to: filter.toDate ? dayRange(filter.toDate, timeZone).to : null,
    recurring: filter.recurring === 'all' ? null : filter.recurring === 'series',
    text: filter.text.trim(),
    newestFirst: filter.newestFirst,
    page: filter.page,
    size: filter.size,
  }
}

/**
 * Consulta de las salas que se ofrecen en el filtro: todos los filtros menos la sala (si no, la sala elegida
 * limitaría sus propias opciones), el orden y la página.
 */
export function toSpacesQuery(filter: MyBookingsFilter, timeZone: string): ListMyBookingSpacesQuery {
  const { status, from, to, recurring, text } = toSearchQuery(filter, timeZone)
  return { status, from, to, recurring, text }
}

/** Si la sala elegida ya no tiene reservas con los demás filtros, hay que quitarla del filtro. */
export function isSpaceStillAvailable(spaceId: number | null, options: readonly { spaceId: number }[]): boolean {
  return spaceId === null || options.some((o) => o.spaceId === spaceId)
}

/** ¿Hay algún filtro aparte del estado y la ordenación? Sirve para «Limpiar filtros» y para el mensaje de vacío. */
export function hasActiveFilters(filter: MyBookingsFilter): boolean {
  return (
    filter.spaceId !== null ||
    filter.fromDate !== '' ||
    filter.toDate !== '' ||
    filter.recurring !== 'all' ||
    filter.text.trim() !== ''
  )
}

/** Cambia de estado: lo próximo se ve de lo más cercano a lo más lejano; lo ya ocurrido, de lo más reciente atrás. */
export function withStatus(filter: MyBookingsFilter, status: MyBookingsStatus): MyBookingsFilter {
  return withFilter(filter, { status, newestFirst: status !== 'UPCOMING' })
}

/** Cambia un filtro y vuelve a la primera página (el resto de cambios conservan la página). */
export function withFilter(filter: MyBookingsFilter, change: Partial<Omit<MyBookingsFilter, 'page'>>): MyBookingsFilter {
  return { ...filter, ...change, page: 0 }
}

/** Quita los filtros opcionales y conserva el estado, el orden y el tamaño de página. */
export function clearFilters(filter: MyBookingsFilter): MyBookingsFilter {
  return {
    ...DEFAULT_MY_BOOKINGS_FILTER,
    status: filter.status,
    newestFirst: filter.newestFirst,
    size: filter.size,
  }
}

/** Posición de una página dentro del total: «11–20 de 53», página 2 de 6. */
export function pageRange(page: { page: number; size: number; total: number; count: number }) {
  const first = page.count === 0 ? 0 : page.page * page.size + 1
  const last = page.page * page.size + page.count
  const pages = Math.max(1, Math.ceil(page.total / page.size))
  return { first, last, pages, hasPrevious: page.page > 0, hasNext: page.page + 1 < pages }
}

/**
 * Números de página que se muestran (a partir de 0) con elipsis: siempre la primera y la última, la actual y sus
 * vecinas; hasta 7 páginas se muestran todas. `'…'` marca un salto.
 */
export function pageWindow(page: number, pages: number): ReadonlyArray<number | '…'> {
  if (pages <= 7) return Array.from({ length: pages }, (_, i) => i)
  const keep = new Set([0, pages - 1, page - 1, page, page + 1])
  // Cerca de los extremos se amplía la ventana para que la fila mida siempre lo mismo.
  if (page <= 2) [1, 2, 3].forEach((n) => keep.add(n))
  if (page >= pages - 3) [pages - 2, pages - 3, pages - 4].forEach((n) => keep.add(n))
  const sorted = [...keep].filter((n) => n >= 0 && n < pages).sort((a, b) => a - b)
  const result: Array<number | '…'> = []
  sorted.forEach((n, i) => {
    if (i > 0 && n - sorted[i - 1] > 1) result.push('…')
    result.push(n)
  })
  return result
}
