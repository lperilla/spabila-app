import { describe, expect, it } from 'vitest'
import { hasEnded, isInProgress } from './model'

describe('isInProgress', () => {
  const booking = { start: '2026-12-04T10:00:00Z', end: '2026-12-04T11:00:00Z' }
  it('una reserva ya empezada y no terminada está en curso', () => {
    expect(isInProgress(booking, new Date('2026-12-04T10:00:00Z'))).toBe(true)
    expect(isInProgress(booking, new Date('2026-12-04T10:30:00Z'))).toBe(true)
    expect(isInProgress(booking, new Date('2026-12-04T10:59:59Z'))).toBe(true)
  })
  it('una reserva futura no', () => {
    expect(isInProgress(booking, new Date('2026-12-04T09:59:59Z'))).toBe(false)
  })
  it('una reserva que ya terminó no está en curso (no se puede ampliar ni finalizar)', () => {
    expect(isInProgress(booking, new Date('2026-12-04T11:00:00Z'))).toBe(false)
    expect(isInProgress(booking, new Date('2026-12-04T15:00:00Z'))).toBe(false)
  })
})

describe('hasEnded', () => {
  const booking = { end: '2026-12-04T11:00:00Z' }
  it('termina justo en su hora de fin', () => {
    expect(hasEnded(booking, new Date('2026-12-04T10:59:59Z'))).toBe(false)
    expect(hasEnded(booking, new Date('2026-12-04T11:00:00Z'))).toBe(true)
  })
})
