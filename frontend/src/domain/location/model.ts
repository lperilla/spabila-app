import type { Day, Slot } from '../shared/time'

export interface CatalogSpace {
  readonly id: number
  readonly name: string
  readonly description?: string
  readonly capacity: number
  readonly minBookingMinutes: number
}

export interface CatalogLocation {
  readonly id: number
  readonly name: string
  readonly description?: string
  readonly address?: string
  readonly timezone: string
  readonly openingHours: readonly Slot[]
  readonly spaces: readonly CatalogSpace[]
}

/** Cierre del lugar tal y como lo ve quien reserva: el tramo y el motivo, nada más. Fechas ISO 8601. */
export interface CatalogClosure {
  readonly start: string
  readonly end: string
  readonly reason?: string
}

/** Cierre semanal en una franja horaria, visible para quien reserva. Horas "HH:MM" y fechas AAAA-MM-DD en la hora local del lugar. */
export interface CatalogRecurringClosure {
  readonly days: readonly Day[]
  readonly start: string
  readonly end: string
  /** Primer y último día (incluidos) en que se aplica; sin límite si falta. */
  readonly validFrom?: string
  readonly validUntil?: string
  readonly reason?: string
}

/** Lugar tal y como lo gestiona un administrador (incluye si está activo). */
export interface ManagedLocation {
  readonly id: number
  readonly name: string
  readonly description?: string
  readonly address?: string
  readonly timezone: string
  readonly active: boolean
}

/** Cierre de todo el lugar (festivo, obras). Las fechas son instantes ISO 8601. */
export interface Closure {
  readonly id: number
  readonly start: string
  readonly end: string
  readonly reason?: string
}

/** Cierre semanal en una franja horaria (hora de comida, fines de semana…) tal y como lo gestiona un administrador. */
export interface RecurringClosure extends CatalogRecurringClosure {
  readonly id: number
}
