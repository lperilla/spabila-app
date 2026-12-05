import { describe, expect, it } from 'vitest'
import { isInProgress } from './model'

describe('isInProgress', () => {
  const booking = { start: '2026-12-04T10:00:00Z' }
  it('una reserva ya empezada está en curso', () => {
    expect(isInProgress(booking, new Date('2026-12-04T10:00:00Z'))).toBe(true)
    expect(isInProgress(booking, new Date('2026-12-04T10:30:00Z'))).toBe(true)
  })
  it('una reserva futura no', () => {
    expect(isInProgress(booking, new Date('2026-12-04T09:59:59Z'))).toBe(false)
  })
})
