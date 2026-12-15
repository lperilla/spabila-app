import type { DeleteLoginAttemptsCommand, LoginAttemptLock, LoginAttemptSort, SearchLoginAttemptsQuery } from './command'
import { dayRange } from '../shared/time'

/** Un correo con intentos de acceso fallidos. */
export interface LoginAttempt {
  readonly email: string
  readonly failures: number
  readonly lastFailureAt: Date
  readonly lockedUntil: Date | null
  /** Bloqueado en el momento de la consulta. */
  readonly locked: boolean
}

export interface LoginAttemptsPage {
  readonly items: readonly LoginAttempt[]
  readonly page: number
  readonly size: number
  readonly total: number
}

/** Filtros tal como los edita quien administra: fechas de calendario (AAAA-MM-DD) y opciones simples. */
export interface LoginAttemptsFilter {
  readonly text: string
  readonly lock: LoginAttemptLock
  /** Número escrito (puede estar vacío o ser inválido). */
  readonly minFailures: string
  /** Primer día (incluido) del último fallo; vacío = sin límite. */
  readonly fromDate: string
  /** Último día (incluido); vacío = sin límite. */
  readonly toDate: string
  readonly sort: LoginAttemptSort
  readonly descending: boolean
  readonly page: number
  readonly size: number
}

export const LOGIN_ATTEMPT_PAGE_SIZES = [10, 25, 50, 100] as const

export const DEFAULT_LOGIN_ATTEMPTS_FILTER: LoginAttemptsFilter = {
  text: '',
  lock: 'ALL',
  minFailures: '',
  fromDate: '',
  toDate: '',
  sort: 'LAST_FAILURE',
  descending: true,
  page: 0,
  size: LOGIN_ATTEMPT_PAGE_SIZES[1],
}

const parseMinFailures = (value: string): number | null => {
  const n = Number.parseInt(value, 10)
  return Number.isFinite(n) && n >= 1 ? n : null
}

/** Los filtros sin paginar; sirven para buscar y para borrar lo mismo que se está viendo. */
export function toCriteria(filter: LoginAttemptsFilter, timeZone: string): DeleteLoginAttemptsCommand {
  return {
    text: filter.text.trim(),
    lock: filter.lock,
    minFailures: parseMinFailures(filter.minFailures),
    from: filter.fromDate ? dayRange(filter.fromDate, timeZone).from : null,
    to: filter.toDate ? dayRange(filter.toDate, timeZone).to : null,
  }
}

/** Las fechas se interpretan en la zona horaria indicada y «hasta» incluye todo ese día. */
export function toSearchQuery(filter: LoginAttemptsFilter, timeZone: string): SearchLoginAttemptsQuery {
  return {
    ...toCriteria(filter, timeZone),
    sort: filter.sort,
    descending: filter.descending,
    page: filter.page,
    size: filter.size,
  }
}

/** ¿Hay algún filtro? Sirve para «Limpiar filtros» y para decir si «borrar» afecta a todo. */
export function hasActiveFilters(filter: LoginAttemptsFilter): boolean {
  return (
    filter.text.trim() !== '' ||
    filter.lock !== 'ALL' ||
    parseMinFailures(filter.minFailures) !== null ||
    filter.fromDate !== '' ||
    filter.toDate !== ''
  )
}

/** Cambia un filtro y vuelve a la primera página. */
export function withFilter(filter: LoginAttemptsFilter, change: Partial<Omit<LoginAttemptsFilter, 'page'>>): LoginAttemptsFilter {
  return { ...filter, ...change, page: 0 }
}

/** Quita los filtros y conserva el orden y el tamaño de página. */
export function clearFilters(filter: LoginAttemptsFilter): LoginAttemptsFilter {
  return { ...DEFAULT_LOGIN_ATTEMPTS_FILTER, sort: filter.sort, descending: filter.descending, size: filter.size }
}
