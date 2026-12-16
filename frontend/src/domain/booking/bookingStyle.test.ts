import { describe, expect, it } from 'vitest'
import { asBookingColor, BOOKING_COLORS, isBookingColor } from './bookingColor'
import { isSingleEmoji, parseEmoji, SUGGESTED_EMOJIS } from './bookingEmoji'

describe('color de la reserva', () => {
  it('solo admite los identificadores de la paleta', () => {
    for (const c of BOOKING_COLORS) expect(isBookingColor(c)).toBe(true)
    for (const c of ['#ff0000', 'red', 'ROSE', 'rose;x:y', '', null, 3]) expect(isBookingColor(c)).toBe(false)
  })

  it('un valor desconocido de la red se trata como sin color', () => {
    expect(asBookingColor('sky')).toBe('sky')
    expect(asBookingColor('url(x)')).toBeUndefined()
    expect(asBookingColor(null)).toBeUndefined()
  })
})

describe('emoji de la reserva', () => {
  it('acepta emojis simples, con variante y compuestos', () => {
    for (const e of ['🙏', '⛪', '❤️', '🛠️', '👨‍👩‍👧', '🇪🇸', '👍🏽', '1️⃣', '🏳️‍🌈']) expect(isSingleEmoji(e)).toBe(true)
  })

  it('rechaza lo que no es un único emoji', () => {
    for (const e of ['', 'a', '1', '#', 'é', 'ab', '🙏🙏', '🙏 ', '🙏\n', '<b>', '🙏a', '👨‍👩‍👧‍👦'.repeat(4)]) {
      expect(isSingleEmoji(e)).toBe(false)
    }
  })

  it('todas las sugerencias son válidas', () => {
    for (const e of SUGGESTED_EMOJIS) expect(isSingleEmoji(e)).toBe(true)
  })

  it('parseEmoji distingue vacío, válido e inválido', () => {
    expect(parseEmoji('  ')).toBeUndefined()
    expect(parseEmoji(' 🎉 ')).toBe('🎉')
    expect(parseEmoji('hola')).toBeNull()
  })
})
