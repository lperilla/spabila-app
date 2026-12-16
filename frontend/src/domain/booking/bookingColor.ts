/**
 * Paleta cerrada de colores de una reserva (los mismos identificadores que `BookingColor.java`: si cambia la lista,
 * cambiarla en los dos sitios). Se guarda y se envía el identificador, nunca un valor CSS.
 */
export const BOOKING_COLORS = [
  'rose',
  'orange',
  'amber',
  'lime',
  'emerald',
  'teal',
  'sky',
  'indigo',
  'violet',
  'slate',
] as const

export type BookingColor = (typeof BOOKING_COLORS)[number]

export function isBookingColor(value: unknown): value is BookingColor {
  return typeof value === 'string' && (BOOKING_COLORS as readonly string[]).includes(value)
}

/** Estrecha un valor de la red: un identificador desconocido se trata como «sin color». */
export function asBookingColor(value: unknown): BookingColor | undefined {
  return isBookingColor(value) ? value : undefined
}
