import { describe, expect, it } from 'vitest'
import { addDays, dayRange, hhmm, isOnSlotGrid, mondayOf, nextSlotStart, SLOT_MINUTES, weekdayIndex, zonedInstant, zonedParts } from './time'

describe('time (zona del lugar)', () => {
  it('interpreta fecha y hora en la zona del lugar, no en la del navegador', () => {
    expect(zonedInstant('2026-12-04', '21:00', 'Europe/Madrid').toISOString()).toBe('2026-12-04T20:00:00.000Z')
    expect(zonedInstant('2026-07-04', '21:00', 'Europe/Madrid').toISOString()).toBe('2026-07-04T19:00:00.000Z')
  })

  it('zonedParts es la inversa de zonedInstant', () => {
    const instant = zonedInstant('2026-03-29', '10:30', 'Europe/Madrid')
    expect(zonedParts(instant, 'Europe/Madrid')).toEqual({ date: '2026-03-29', time: '10:30' })
  })

  it('el día del cambio de hora dura 23 horas', () => {
    const { from, to } = dayRange('2026-03-29', 'Europe/Madrid')
    expect((to.getTime() - from.getTime()) / 3_600_000).toBe(23)
  })

  it('nextSlotStart sube al siguiente múltiplo de 30 minutos con el reloj recibido', () => {
    expect(nextSlotStart('Europe/Madrid', new Date('2026-12-04T10:07:00Z'))).toEqual({ date: '2026-12-04', time: '11:30' })
    expect(nextSlotStart('Europe/Madrid', new Date('2026-12-04T10:30:00Z'))).toEqual({ date: '2026-12-04', time: '12:00' })
  })

  it('calendario: lunes de la semana, días y posición', () => {
    expect(mondayOf('2026-12-04')).toBe('2026-11-30') // viernes
    expect(mondayOf('2026-12-06')).toBe('2026-11-30') // domingo
    expect(addDays('2026-12-30', 3)).toBe('2027-01-02')
    expect(weekdayIndex('2026-12-04')).toBe(4)
  })

  it('hhmm formatea minutos desde medianoche', () => {
    expect(hhmm(0)).toBe('00:00')
    expect(hhmm(9 * 60 + 5)).toBe('09:05')
    expect(hhmm(23 * 60 + 45)).toBe('23:45')
  })
})

describe('rejilla de huecos', () => {
  it('SLOT_MINUTES es 30 y isOnSlotGrid distingue las horas de la rejilla', () => {
    expect(SLOT_MINUTES).toBe(30)
    expect(isOnSlotGrid('10:00')).toBe(true)
    expect(isOnSlotGrid('10:30')).toBe(true)
    expect(isOnSlotGrid('10:15')).toBe(false)
    expect(isOnSlotGrid('10:45')).toBe(false)
  })
})
