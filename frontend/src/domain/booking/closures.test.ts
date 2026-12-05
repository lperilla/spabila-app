import { describe, expect, it } from 'vitest'
import { closureRanges, endOptions, openSlots, startOptions } from './availability'

const MADRID = 'Europe/Madrid'
const hours = (['MONDAY', 'TUESDAY'] as const).map((day) => ({ day, open: '08:00', close: '20:00' }))
const place = (closures: { start: string; end: string; reason?: string }[]) => ({
  openingHours: hours,
  timezone: MADRID,
  closures,
})
// Lunes 2027-01-11 en Madrid (UTC+1).
const MONDAY = '2027-01-11'

describe('cierres puntuales del lugar', () => {
  it('closureRanges: parte del cierre que cae en ese día, en la hora del lugar', () => {
    // 13:00-15:00 en Madrid.
    const ranges = closureRanges([{ start: '2027-01-11T12:00:00Z', end: '2027-01-11T14:00:00Z', reason: 'Obras' }], MONDAY, MADRID)
    expect(ranges).toEqual([{ start: 13 * 60, end: 15 * 60, reason: 'Obras' }])
  })

  it('closureRanges: un cierre de varios días se recorta a cada día', () => {
    const closure = { start: '2027-01-10T23:00:00Z', end: '2027-01-12T23:00:00Z' } // lun 00:00 → mié 00:00 (Madrid)
    expect(closureRanges([closure], MONDAY, MADRID)).toEqual([{ start: 0, end: 24 * 60, reason: undefined }])
    expect(closureRanges([closure], '2027-01-12', MADRID)).toEqual([{ start: 0, end: 24 * 60, reason: undefined }])
    expect(closureRanges([closure], '2027-01-13', MADRID)).toEqual([])
    expect(closureRanges([closure], '2027-01-09', MADRID)).toEqual([])
  })

  it('openSlots: parte el horario alrededor del cierre', () => {
    const closure = { start: '2027-01-11T12:00:00Z', end: '2027-01-11T14:00:00Z' } // 13:00-15:00
    expect(openSlots(place([closure]), MONDAY)).toEqual([
      [8 * 60, 13 * 60],
      [15 * 60, 20 * 60],
    ])
    expect(openSlots(place([closure]), '2027-01-12')).toEqual([[8 * 60, 20 * 60]])
  })

  it('un cierre de todo el día deja el día sin horas', () => {
    const closure = { start: '2027-01-10T23:00:00Z', end: '2027-01-11T23:00:00Z' }
    expect(openSlots(place([closure]), MONDAY)).toEqual([])
    expect(startOptions(place([closure]), { minBookingMinutes: 15 }, MONDAY, '2027-01-01', new Date('2027-01-05T10:00:00Z'))).toEqual([])
  })

  it('las horas de inicio y fin respetan el cierre', () => {
    const location = place([{ start: '2027-01-11T12:00:00Z', end: '2027-01-11T14:00:00Z' }])
    const starts = startOptions(location, { minBookingMinutes: 30 }, MONDAY, '2027-01-01', new Date('2027-01-05T10:00:00Z'))
    expect(starts).not.toContain('13:00')
    expect(starts).not.toContain('14:45')
    expect(starts).toContain('12:30')
    expect(starts).toContain('15:00')
    // Desde 12:00 solo se puede terminar como muy tarde a las 13:00.
    expect(endOptions(location, { minBookingMinutes: 30 }, MONDAY, '12:00').at(-1)).toBe('13:00')
  })

  it('sin cierres el resultado es el del horario semanal', () => {
    expect(openSlots(place([]), MONDAY)).toEqual([[8 * 60, 20 * 60]])
  })
})
