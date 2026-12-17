import type { CatalogClosure, CatalogLocation, CatalogRecurringClosure, CatalogSpace } from '../location/model'
import { addDays, DAYS, hhmm, minutesOf, nextSlotStart, SLOT_MINUTES, weekdayIndex, zonedInstant, zonedParts } from '../shared/time'

/** Cierres puntuales del lugar (festivos, obras). Sin ellos, solo cuenta el horario semanal. */
interface WithClosures {
  readonly closures?: readonly CatalogClosure[]
  readonly recurringClosures?: readonly CatalogRecurringClosure[]
}
type OpeningHours = Pick<CatalogLocation, 'openingHours'> & WithClosures & { readonly timezone?: string }
type Place = Pick<CatalogLocation, 'openingHours' | 'timezone'> & WithClosures
type MinimumDuration = Pick<CatalogSpace, 'minBookingMinutes'>

/** Tramo [inicio, fin) en minutos de un día cubierto por un cierre, con su motivo. */
export interface ClosureRange {
  readonly start: number
  readonly end: number
  readonly reason?: string
}

/** Partes de cada cierre que caen en ese día (en la zona del lugar), en minutos desde las 00:00. */
export function closureRanges(closures: readonly CatalogClosure[], date: string, timeZone: string): ClosureRange[] {
  const dayFrom = zonedInstant(date, '00:00', timeZone).getTime()
  const dayTo = zonedInstant(addDays(date, 1), '00:00', timeZone).getTime()
  const ranges: ClosureRange[] = []
  for (const closure of closures) {
    const from = Math.max(new Date(closure.start).getTime(), dayFrom)
    const to = Math.min(new Date(closure.end).getTime(), dayTo)
    if (to <= from) continue
    const start = minutesOf(zonedParts(new Date(from), timeZone).time)
    const end = to === dayTo ? 24 * 60 : minutesOf(zonedParts(new Date(to), timeZone).time)
    ranges.push({ start, end, reason: closure.reason })
  }
  return ranges.sort((a, b) => a.start - b.start)
}

/** Franjas de cierre semanal que se aplican en esa fecha del lugar, en minutos desde las 00:00. */
export function recurringClosureRanges(closures: readonly CatalogRecurringClosure[], date: string): ClosureRange[] {
  const day = DAYS[weekdayIndex(date)].day
  return closures
    .filter(
      (c) =>
        c.days.includes(day) && (!c.validFrom || date >= c.validFrom) && (!c.validUntil || date <= c.validUntil),
    )
    .map((c) => ({ start: minutesOf(c.start), end: minutesOf(c.end), reason: c.reason }))
    .sort((a, b) => a.start - b.start)
}

/** Todos los cierres (puntuales y semanales) que tocan esa fecha, ordenados por hora de inicio. */
export function closuresOn(
  closures: readonly CatalogClosure[],
  recurringClosures: readonly CatalogRecurringClosure[],
  date: string,
  timeZone: string,
): ClosureRange[] {
  return [...closureRanges(closures, date, timeZone), ...recurringClosureRanges(recurringClosures, date)].sort(
    (a, b) => a.start - b.start,
  )
}

function subtract(slots: [number, number][], cuts: readonly ClosureRange[]): [number, number][] {
  let result = slots
  for (const cut of cuts) {
    result = result.flatMap(([open, close]): [number, number][] => {
      if (cut.end <= open || cut.start >= close) return [[open, close]]
      const parts: [number, number][] = []
      if (cut.start > open) parts.push([open, cut.start])
      if (cut.end < close) parts.push([cut.end, close])
      return parts
    })
  }
  return result
}

/**
 * Tramos de apertura [abre, cierra) en minutos de ese día, con los que se tocan unidos (igual que el servidor),
 * sin las horas cubiertas por un cierre puntual.
 */
export function openSlots(location: OpeningHours, date: string): [number, number][] {
  const day = DAYS[weekdayIndex(date)].day
  const sorted = location.openingHours
    .filter((s) => s.day === day)
    .map((s) => [minutesOf(s.open), minutesOf(s.close)] as [number, number])
    .sort((a, b) => a[0] - b[0])
  const merged: [number, number][] = []
  for (const [o, c] of sorted) {
    const last = merged[merged.length - 1]
    if (last && o <= last[1]) last[1] = Math.max(last[1], c)
    else merged.push([o, c])
  }
  const cuts = [
    ...(location.closures?.length && location.timezone ? closureRanges(location.closures, date, location.timezone) : []),
    ...recurringClosureRanges(location.recurringClosures ?? [], date),
  ]
  return cuts.length === 0 ? merged : subtract(merged, cuts)
}

/** Horas de inicio posibles: dentro del horario del sitio, que quepa la duración mínima y no pasadas si es hoy. */
export function startOptions(location: Place, space: MinimumDuration, date: string, today: string, now: Date): string[] {
  const earliest = date === today ? minutesOf(nextSlotStart(location.timezone, now).time) : 0
  const result: string[] = []
  for (const [open, close] of openSlots(location, date)) {
    for (let t = Math.ceil(open / SLOT_MINUTES) * SLOT_MINUTES; t + space.minBookingMinutes <= close && t < 24 * 60; t += SLOT_MINUTES) {
      if (t >= earliest) result.push(hhmm(t))
    }
  }
  return result
}

/** Horas de fin posibles para un inicio: dentro del mismo tramo de apertura y respetando la duración mínima. */
export function endOptions(location: OpeningHours, space: MinimumDuration, date: string, start: string): string[] {
  const s = minutesOf(start)
  const slot = openSlots(location, date).find(([open, close]) => open <= s && s < close)
  if (!slot) return []
  const result: string[] = []
  for (let t = s + space.minBookingMinutes; t <= slot[1] && t < 24 * 60; t += SLOT_MINUTES) result.push(hhmm(t))
  return result
}

/** Ajusta inicio y fin para que sean valores que se puedan elegir; si el día no admite ninguno, quedan vacíos. */
export function normalizeRange(
  location: Place,
  space: MinimumDuration,
  date: string,
  today: string,
  now: Date,
  start: string,
  end: string,
): { start: string; end: string } {
  const starts = startOptions(location, space, date, today, now)
  if (starts.length === 0) return { start: '', end: '' }
  const s = starts.includes(start) ? start : (starts.find((t) => t >= start) ?? starts[0])
  const ends = endOptions(location, space, date, s)
  return { start: s, end: ends.includes(end) ? end : ends[0] }
}

/** Tramos [inicio, fin) en minutos en los que el lugar está cerrado ese día, dentro del rango visible. */
export function closedRanges(location: OpeningHours, dayIndex: number, from: number, to: number): [number, number][] {
  const open = location.openingHours
    .filter((s) => s.day === DAYS[dayIndex].day)
    .map((s) => [minutesOf(s.open), minutesOf(s.close)] as [number, number])
    .sort((a, b) => a[0] - b[0])
  const closed: [number, number][] = []
  let cursor = from
  for (const [o, c] of open) {
    if (o > cursor) closed.push([cursor, Math.min(o, to)])
    cursor = Math.max(cursor, c)
  }
  if (cursor < to) closed.push([cursor, to])
  return closed.filter(([a, b]) => b > a)
}
