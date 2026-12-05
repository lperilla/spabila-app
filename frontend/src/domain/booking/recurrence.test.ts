import { describe, expect, it } from 'vitest'
import type { RecurrencePattern } from './model'
import { recurrenceDates, recurrenceProblem } from './recurrence'

// 2027-01-11 es lunes.
const MONDAY = '2027-01-11'
const count = (n: number, days: RecurrencePattern['daysOfWeek'] = [], intervalWeeks = 1): RecurrencePattern => ({
  intervalWeeks,
  daysOfWeek: days,
  end: { kind: 'count', occurrences: n },
})
const until = (date: string, days: RecurrencePattern['daysOfWeek'] = [], intervalWeeks = 1): RecurrencePattern => ({
  intervalWeeks,
  daysOfWeek: days,
  end: { kind: 'until', until: date },
})

describe('recurrenceDates (mismas reglas que el servidor)', () => {
  it('sin días: cada semana el día de la primera reserva', () => {
    expect(recurrenceDates(MONDAY, count(3))).toEqual(['2027-01-11', '2027-01-18', '2027-01-25'])
  })
  it('cada 2 semanas', () => {
    expect(recurrenceDates(MONDAY, count(3, ['MONDAY'], 2))).toEqual(['2027-01-11', '2027-01-25', '2027-02-08'])
  })
  it('varios días por semana, en orden', () => {
    expect(recurrenceDates(MONDAY, count(5, ['FRIDAY', 'MONDAY', 'WEDNESDAY']))).toEqual([
      '2027-01-11', '2027-01-13', '2027-01-15', '2027-01-18', '2027-01-20',
    ])
  })
  it('salta los días de la primera semana anteriores a la fecha de inicio', () => {
    expect(recurrenceDates('2027-01-13', count(3, ['MONDAY', 'WEDNESDAY']))).toEqual([
      '2027-01-13', '2027-01-18', '2027-01-20',
    ])
  })
  it('si el día de inicio no está elegido, empieza el primer día elegido', () => {
    expect(recurrenceDates(MONDAY, count(2, ['WEDNESDAY']))).toEqual(['2027-01-13', '2027-01-20'])
  })
  it('hasta una fecha, inclusive', () => {
    expect(recurrenceDates(MONDAY, until('2027-01-21', ['MONDAY', 'THURSDAY']))).toEqual([
      '2027-01-11', '2027-01-14', '2027-01-18', '2027-01-21',
    ])
  })
  it('una fecha final anterior no da ninguna reserva', () => {
    expect(recurrenceDates(MONDAY, until('2027-01-01'))).toEqual([])
  })
  it('con demasiadas reservas devuelve una de más para poder avisar', () => {
    expect(recurrenceDates(MONDAY, until('2030-01-01', ['MONDAY', 'TUESDAY']))).toHaveLength(53)
  })
})

describe('recurrenceProblem', () => {
  it('acepta de 2 a 52 reservas', () => {
    expect(recurrenceProblem(Array(2).fill('x'))).toBeNull()
    expect(recurrenceProblem(Array(52).fill('x'))).toBeNull()
  })
  it('rechaza menos de 2 y más de 52', () => {
    expect(recurrenceProblem(['x'])).toMatch(/al menos 2/)
    expect(recurrenceProblem(Array(53).fill('x'))).toMatch(/más de 52/)
  })
})
