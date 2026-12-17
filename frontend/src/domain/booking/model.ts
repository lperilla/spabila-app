import type { Day } from '../shared/time'
import type { BookingColor } from './bookingColor'

/** Las fechas y horas son instantes en ISO 8601 (UTC); la zona del lugar solo se aplica al mostrarlas. */

export type BookingStatus = 'CONFIRMED' | 'CANCELLED'

/** Qué reservas propias se buscan: próximas (incluye en curso), pasadas, canceladas o todas. */
export type MyBookingsStatus = 'UPCOMING' | 'PAST' | 'CANCELLED' | 'ALL'

/** Sala en la que la persona tiene reservas que cumplen unos filtros (para el selector de sala de «Reservas»). */
export interface MyBookingSpace {
  readonly spaceId: number
  readonly spaceName: string
  readonly locationId: number
  readonly locationName: string
}

export interface MyBooking {
  readonly id: number
  readonly spaceId: number
  readonly spaceName: string
  readonly locationId: number
  readonly locationName: string
  readonly timezone: string
  readonly start: string
  readonly end: string
  readonly reason?: string
  /** La reserva forma parte de una serie semanal. */
  readonly recurring?: boolean
  readonly status: BookingStatus
  /** Personalización opcional de esta reserva (no de la sala ni de la persona). */
  readonly color?: BookingColor
  readonly emoji?: string
}

/** Una página de resultados (`page` empieza en 0) y el total de elementos que cumplen la búsqueda. */
export interface Page<T> {
  readonly items: readonly T[]
  readonly page: number
  readonly size: number
  readonly total: number
}

export interface BusySlot {
  readonly start: string
  readonly end: string
}

/**
 * Lo que ve cualquiera en el calendario: tramo, nombre, motivo, color y emoji. Del correo no hay campo: no se puede
 * mostrar.
 */
export interface CalendarEntry {
  /** Solo viene si puedes gestionar la reserva (es tuya o eres admin). */
  readonly id: number | null
  readonly spaceId: number
  readonly start: string
  readonly end: string
  readonly manageable: boolean
  readonly bookedBy: string
  readonly reason?: string | null
  /** Solo se informa si puedes gestionar la reserva. */
  readonly recurring?: boolean
  readonly color?: BookingColor
  readonly emoji?: string
}

/** Reserva confirmada que aún no ha terminado, vista por un administrador (incluye quién reservó). */
export interface UpcomingBooking {
  readonly id: number
  readonly userEmail: string
  readonly userName: string
  readonly spaceName: string
  readonly locationName: string
  readonly start: string
  readonly end: string
  readonly reason?: string
  readonly color?: BookingColor
  readonly emoji?: string
}

/** Hasta cuándo se repite una serie: un número de reservas o una fecha final (AAAA-MM-DD, inclusive). */
export type RecurrenceEnd =
  | { readonly kind: 'count'; readonly occurrences: number }
  | { readonly kind: 'until'; readonly until: string }

/** Cada `intervalWeeks` semanas, en los `daysOfWeek` indicados (vacío = el día de la primera reserva), hasta `end`. */
export interface RecurrencePattern {
  readonly intervalWeeks: number
  readonly daysOfWeek: readonly Day[]
  readonly end: RecurrenceEnd
}

/** Qué pasaría con una fecha de la serie al aplicar un cambio (igual que `PreviewState` del backend). */
export type PreviewState = 'KEEP' | 'CREATE' | 'CANCEL' | 'CONFLICT'

export interface SeriesPreviewItem {
  /** `null` si la reserva aún no existe (se crearía). */
  readonly bookingId: number | null
  readonly start: string
  readonly end: string
  readonly state: PreviewState
  /** Regla incumplida (solo en `CONFLICT`). */
  readonly code?: string
  /** Un conflicto puntual (sala ocupada, cierre) que se puede omitir; los demás bloquean. */
  readonly skippable: boolean
}

/** Resultado, sin guardar nada, de aplicar un cambio a una serie. La autoridad es el servidor. */
export interface SeriesPreview {
  readonly items: readonly SeriesPreviewItem[]
  readonly hasConflicts: boolean
  readonly hasBlockingConflicts: boolean
}

/** ¿La vista previa pide que la persona la revise antes de guardar (conflictos o reservas que se cancelarían)? */
export const needsReview = (preview: SeriesPreview): boolean =>
  preview.hasConflicts || preview.items.some((i) => i.state === 'CANCEL')

export interface CreatedBooking {
  readonly id: number
}

/**
 * Una reserva en curso (ya empezó y aún no ha terminado) se puede finalizar o ampliar; una futura, cancelar; una que ya
 * terminó no admite ninguna acción (mismo criterio que `Booking.requireInProgress`). `now` lo aporta quien llama.
 */
export function isInProgress(booking: { readonly start: string; readonly end: string }, now: Date): boolean {
  return new Date(booking.start).getTime() <= now.getTime() && new Date(booking.end).getTime() > now.getTime()
}

/** La reserva ya terminó: no se puede ampliar, finalizar, modificar ni cancelar. */
export function hasEnded(booking: { readonly end: string }, now: Date): boolean {
  return new Date(booking.end).getTime() <= now.getTime()
}

/** Una reserva se puede gestionar (modificar, cancelar, finalizar, ampliar) si está confirmada y no ha terminado. */
export function isManageable(booking: Pick<MyBooking, 'status' | 'end'>, now: Date): boolean {
  return booking.status === 'CONFIRMED' && new Date(booking.end).getTime() > now.getTime()
}
