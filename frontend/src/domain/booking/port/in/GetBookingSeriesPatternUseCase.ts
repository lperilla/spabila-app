import type { RecurrencePattern } from '../../model'

export interface GetBookingSeriesPatternUseCase {
  /** Patrón deducido de la serie de la reserva (para precargar el formulario), o `null`. */
  execute(bookingId: number): Promise<RecurrencePattern | null>
}
