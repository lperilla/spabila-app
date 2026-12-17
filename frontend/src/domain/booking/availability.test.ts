import { describe, expect, it } from 'vitest'
import type { Slot } from '../shared/time'
import { closedRanges, endOptions, normalizeRange, openSlots, startOptions } from './availability'

// 2026-12-04 es viernes; 2026-12-05, sábado.
const FRIDAY = '2026-12-04'
const SATURDAY = '2026-12-05'
const openingHours: Slot[] = [
  { day: 'FRIDAY', open: '09:00', close: '12:00' },
  { day: 'FRIDAY', open: '12:00', close: '14:00' }, // se toca con el anterior: se unen
  { day: 'FRIDAY', open: '16:00', close: '20:00' },
]
const location = { timezone: 'Europe/Madrid', openingHours }
const space = { minBookingMinutes: 30 }
const NOON = new Date('2026-12-04T11:00:00Z') // 12:00 en Madrid

describe('openSlots', () => {
  it('une los tramos que se tocan y deja los demás', () => {
    expect(openSlots(location, FRIDAY)).toEqual([[540, 840], [960, 1200]])
  })
  it('un día sin horario está cerrado', () => {
    expect(openSlots(location, SATURDAY)).toEqual([])
  })
})

describe('startOptions', () => {
  it('ofrece pasos de 30 minutos dentro del horario y deja caber la duración mínima', () => {
    const starts = startOptions(location, space, FRIDAY, '2026-12-01', NOON)
    expect(starts[0]).toBe('09:00')
    expect(starts).toContain('13:30')
    expect(starts).not.toContain('13:15') // fuera de la rejilla de 30 minutos
    expect(starts).not.toContain('13:45')
    expect(starts).not.toContain('14:00')
    expect(starts).toContain('16:00')
    expect(starts[starts.length - 1]).toBe('19:30')
  })
  it('si es hoy, no ofrece horas pasadas (siguiente múltiplo de 30 min del reloj del lugar)', () => {
    const starts = startOptions(location, space, FRIDAY, FRIDAY, NOON)
    expect(starts[0]).toBe('12:30')
  })
  it('un día cerrado no tiene horas', () => {
    expect(startOptions(location, space, SATURDAY, '2026-12-01', NOON)).toEqual([])
  })
})

describe('endOptions', () => {
  it('respeta la duración mínima y no cruza el cierre del tramo', () => {
    expect(endOptions(location, space, FRIDAY, '13:00')).toEqual(['13:30', '14:00'])
  })
  it('un inicio fuera de horario no tiene fin', () => {
    expect(endOptions(location, space, FRIDAY, '15:00')).toEqual([])
  })
})

describe('normalizeRange', () => {
  it('conserva una selección válida', () => {
    expect(normalizeRange(location, space, FRIDAY, '2026-12-01', NOON, '10:00', '11:00')).toEqual({
      start: '10:00',
      end: '11:00',
    })
  })
  it('ajusta un inicio imposible al siguiente posible', () => {
    expect(normalizeRange(location, space, FRIDAY, '2026-12-01', NOON, '14:00', '15:00')).toEqual({
      start: '16:00',
      end: '16:30',
    })
  })
  it('si el día no admite ninguna hora, devuelve vacío', () => {
    expect(normalizeRange(location, space, SATURDAY, '2026-12-01', NOON, '10:00', '11:00')).toEqual({
      start: '',
      end: '',
    })
  })
})

describe('closedRanges', () => {
  it('devuelve los huecos cerrados dentro del rango visible', () => {
    expect(closedRanges(location, 4, 8 * 60, 21 * 60)).toEqual([[480, 540], [840, 960], [1200, 1260]])
  })
  it('un día sin horario está cerrado entero', () => {
    expect(closedRanges(location, 5, 8 * 60, 22 * 60)).toEqual([[480, 1320]])
  })
})
