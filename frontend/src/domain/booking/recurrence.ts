import { addDays, DAYS, mondayOf, weekdayIndex } from '../shared/time'
import type { RecurrencePattern } from './model'

export const MIN_OCCURRENCES = 2
export const MAX_OCCURRENCES = 52
export const MAX_INTERVAL_WEEKS = 52

/**
 * Fechas (AAAA-MM-DD, en la zona del lugar) de las reservas de una serie, igual que las calcula el servidor:
 * las semanas van de lunes a domingo y se cuentan desde la de la fecha de inicio; la primera reserva es el primer día
 * elegido que no sea anterior a esa fecha. Si hay más de MAX_OCCURRENCES devuelve una de más para que se pueda avisar.
 */
export function recurrenceDates(firstDate: string, pattern: RecurrencePattern): string[] {
  const days = new Set(pattern.daysOfWeek.length > 0 ? pattern.daysOfWeek : [DAYS[weekdayIndex(firstDate)].day])
  const weekStart = mondayOf(firstDate)
  const result: string[] = []
  for (let week = 0; week < 5000; week += pattern.intervalWeeks) {
    const monday = addDays(weekStart, week * 7)
    for (let i = 0; i < 7; i++) {
      if (!days.has(DAYS[i].day)) continue
      const date = addDays(monday, i)
      if (date < firstDate) continue
      const finished = pattern.end.kind === 'count' ? result.length >= pattern.end.occurrences : date > pattern.end.until
      if (finished || result.length > MAX_OCCURRENCES) return result
      result.push(date)
    }
  }
  return result
}

/** Motivo por el que la serie no es válida, o `null` si lo es (el servidor lo vuelve a comprobar). */
export function recurrenceProblem(dates: readonly string[]): string | null {
  if (dates.length < MIN_OCCURRENCES) return `La serie debe tener al menos ${MIN_OCCURRENCES} reservas.`
  if (dates.length > MAX_OCCURRENCES) return `La serie no puede tener más de ${MAX_OCCURRENCES} reservas.`
  return null
}
