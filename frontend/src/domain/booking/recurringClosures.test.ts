import { describe, expect, it } from 'vitest'
import { closuresOn, openSlots, recurringClosureRanges } from './availability'
import type { CatalogRecurringClosure } from '../location/model'
import { summarizeDays, type Day } from '../shared/time'

// 2027-01-09 es sábado, 2027-01-10 domingo, 2027-01-11 lunes.
const weekendLunch: CatalogRecurringClosure = {
  days: ['SATURDAY', 'SUNDAY'],
  start: '13:30',
  end: '15:30',
  reason: 'Comida',
}

describe('cierres semanales por franja horaria', () => {
  it('se aplican solo los días elegidos', () => {
    expect(recurringClosureRanges([weekendLunch], '2027-01-09')).toEqual([{ start: 810, end: 930, reason: 'Comida' }])
    expect(recurringClosureRanges([weekendLunch], '2027-01-10')).toHaveLength(1)
    expect(recurringClosureRanges([weekendLunch], '2027-01-11')).toEqual([])
  })

  it('respetan el rango de fechas, con los extremos incluidos', () => {
    const limited = { ...weekendLunch, validFrom: '2027-01-10', validUntil: '2027-01-10' }
    expect(recurringClosureRanges([limited], '2027-01-09')).toEqual([])
    expect(recurringClosureRanges([limited], '2027-01-10')).toHaveLength(1)
    expect(recurringClosureRanges([limited], '2027-01-16')).toEqual([])
  })

  it('openSlots quita la franja del horario de ese día y no toca otros días', () => {
    const openingHours = (['SATURDAY', 'MONDAY'] as Day[]).map((day) => ({ day, open: '09:00', close: '20:00' }))
    const place = { openingHours, timezone: 'Europe/Madrid', recurringClosures: [weekendLunch] }
    expect(openSlots(place, '2027-01-09')).toEqual([
      [540, 810],
      [930, 1200],
    ])
    expect(openSlots(place, '2027-01-11')).toEqual([[540, 1200]])
  })

  it('closuresOn junta puntuales y semanales por hora de inicio', () => {
    const oneOff = [{ start: '2027-01-09T07:00:00Z', end: '2027-01-09T08:00:00Z', reason: 'Obras' }] // 08:00–09:00 en Madrid
    const ranges = closuresOn(oneOff, [weekendLunch], '2027-01-09', 'Europe/Madrid')
    expect(ranges.map((r) => r.reason)).toEqual(['Obras', 'Comida'])
  })

  it('summarizeDays los nombra en plural y en orden de semana', () => {
    expect(summarizeDays(['SUNDAY', 'SATURDAY'])).toBe('sábados y domingos')
    expect(summarizeDays(['FRIDAY', 'MONDAY', 'WEDNESDAY'])).toBe('lunes, miércoles y viernes')
    expect(summarizeDays(['TUESDAY'])).toBe('martes')
    expect(summarizeDays(['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'])).toBe('todos los días')
  })
})
