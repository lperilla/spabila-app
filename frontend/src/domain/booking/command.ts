import type { BookingColor } from './bookingColor'
import type { MyBookingsStatus, RecurrencePattern } from './model'

/** Qué hacer si alguna fecha de una serie no se puede reservar: nada (`FAIL`) u omitirla (`SKIP_CONFLICTS`). */
export type ConflictPolicy = 'FAIL' | 'SKIP_CONFLICTS'

export interface CreateBookingCommand {
  readonly spaceId: number
  readonly start: Date
  readonly end: Date
  readonly reason?: string
  /** Opcionales; al modificar, ausente o `null` los quita (hay que reenviar los vigentes). */
  readonly color?: BookingColor | null
  readonly emoji?: string | null
}

/** `start`/`end` son la primera reserva; el patrón dice cómo se repite. */
export interface CreateRecurringBookingCommand extends CreateBookingCommand {
  readonly pattern: RecurrencePattern
  /** Por defecto `FAIL`: nunca se omite nada sin pedirlo. */
  readonly conflictPolicy?: ConflictPolicy
}

/** Mueve una reserva futura a otra sala, día u hora (o cambia su motivo). */
export interface UpdateBookingCommand extends CreateBookingCommand {
  readonly bookingId: number
}

/** Qué reservas de una serie alcanza una modificación (igual que `EditScope` del backend). */
export type EditScope = 'THIS_OCCURRENCE' | 'THIS_AND_FOLLOWING' | 'ENTIRE_SERIES'

/** Modifica una reserva y, según el alcance, las siguientes o todas las de su serie (todo o nada). */
export interface UpdateBookingSeriesCommand extends UpdateBookingCommand {
  readonly scope: EditScope
  /** Redefine los días, la periodicidad y el final de la serie (solo con `THIS_AND_FOLLOWING`). */
  readonly pattern?: RecurrencePattern
  readonly conflictPolicy?: ConflictPolicy
}

/** Aplica motivo, color y emoji de una reserva a las siguientes de su serie (ausentes o `null` los quitan). */
export interface UpdateBookingSeriesStyleCommand {
  readonly bookingId: number
  readonly reason?: string
  readonly color?: BookingColor | null
  readonly emoji?: string | null
}

export interface ExtendBookingCommand {
  readonly bookingId: number
  readonly end: Date
}

export interface ListCalendarQuery {
  readonly locationId: number
  /** `null` = todas las salas del lugar. */
  readonly spaceId: number | null
  readonly from: Date
  readonly to: Date
}

export interface ListAgendaQuery {
  readonly spaceId: number
  readonly from: Date
  readonly to: Date
}

/** Búsqueda paginada de las reservas de cualquier persona (administración): mismos filtros que las propias. */
export type SearchBookingsQuery = SearchMyBookingsQuery

/** Salas con reservas propias que cumplen los filtros: los de la búsqueda salvo sala, orden y página. */
export type ListMyBookingSpacesQuery = Omit<SearchMyBookingsQuery, 'spaceId' | 'newestFirst' | 'page' | 'size'>

/** Búsqueda paginada de las reservas propias. `from`/`to` acotan el inicio (`to` excluido). */
export interface SearchMyBookingsQuery {
  readonly status: MyBookingsStatus
  /** `null` = todas las salas. */
  readonly spaceId: number | null
  readonly from: Date | null
  readonly to: Date | null
  /** `true` = solo series, `false` = solo sueltas, `null` = todas. */
  readonly recurring: boolean | null
  readonly text: string
  readonly newestFirst: boolean
  readonly page: number
  readonly size: number
}
