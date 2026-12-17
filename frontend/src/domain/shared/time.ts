// Las horas de reserva y de cierre se interpretan en la zona horaria del LUGAR, no en la del navegador.

function offsetMs(utcMs: number, timeZone: string): number {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).formatToParts(new Date(utcMs))
  const get = (type: string) => Number(parts.find((p) => p.type === type)!.value)
  const asUtc = Date.UTC(get('year'), get('month') - 1, get('day'), get('hour'), get('minute'), get('second'))
  return asUtc - Math.floor(utcMs / 1000) * 1000
}

/** Instante UTC que corresponde a "fecha + hora" vistas en la zona horaria indicada. */
export function zonedInstant(date: string, time: string, timeZone: string): Date {
  const [y, m, d] = date.split('-').map(Number)
  const [hh, mm] = time.split(':').map(Number)
  const guess = Date.UTC(y, m - 1, d, hh, mm)
  const first = guess - offsetMs(guess, timeZone)
  const second = guess - offsetMs(first, timeZone) // corrige si cruzamos un cambio de hora
  return new Date(second)
}

const pad = (n: number) => String(n).padStart(2, '0')

/** Minutos desde las 00:00 → "HH:MM". */
export const hhmm = (min: number) => `${pad(Math.floor(min / 60))}:${pad(min % 60)}`

/** Fecha (AAAA-MM-DD) y hora (HH:MM) de un instante vistas en la zona horaria indicada. */
export function zonedParts(instant: Date, timeZone: string): { date: string; time: string } {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).formatToParts(instant)
  const get = (type: string) => parts.find((p) => p.type === type)!.value
  return { date: `${get('year')}-${get('month')}-${get('day')}`, time: `${get('hour')}:${get('minute')}` }
}

/**
 * Granularidad de los huecos de reserva (inicio, fin y duración mínima): única fuente en el frontend.
 * Debe coincidir con `TimeSlot.MINUTES` del backend.
 */
export const SLOT_MINUTES = 30

/** ¿La hora "HH:MM" cae en la rejilla de huecos? */
export function isOnSlotGrid(time: string): boolean {
  return Number(time.split(':')[1]) % SLOT_MINUTES === 0
}

/** Hoy y la próxima hora válida para reservar (siguiente múltiplo del hueco), según el reloj del lugar. */
export function nextSlotStart(timeZone: string, now: Date): { date: string; time: string } {
  const SLOT = SLOT_MINUTES * 60 * 1000
  return zonedParts(new Date(Math.ceil((now.getTime() + 1) / SLOT) * SLOT), timeZone)
}

/** Suma minutos a una hora "HH:MM" (sin pasar del último hueco del día, porque no se reserva cruzando la medianoche). */
export function addMinutes(time: string, minutes: number): string {
  const [h, m] = time.split(':').map(Number)
  const total = Math.min(h * 60 + m + minutes, 24 * 60 - SLOT_MINUTES)
  return `${pad(Math.floor(total / 60))}:${pad(total % 60)}`
}

/** Instantes [inicio, fin) del día local indicado. */
export function dayRange(date: string, timeZone: string): { from: Date; to: Date } {
  const [y, m, d] = date.split('-').map(Number)
  const next = new Date(Date.UTC(y, m - 1, d + 1))
  const nextDate = `${next.getUTCFullYear()}-${pad(next.getUTCMonth() + 1)}-${pad(next.getUTCDate())}`
  return { from: zonedInstant(date, '00:00', timeZone), to: zonedInstant(nextDate, '00:00', timeZone) }
}

export function formatInZone(iso: string, timeZone: string): string {
  return new Intl.DateTimeFormat('es-ES', { timeZone, dateStyle: 'medium', timeStyle: 'short' }).format(new Date(iso))
}

export type Day = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY'

export const DAYS: { day: Day; short: string; long: string }[] = [
  { day: 'MONDAY', short: 'Lun', long: 'Lunes' },
  { day: 'TUESDAY', short: 'Mar', long: 'Martes' },
  { day: 'WEDNESDAY', short: 'Mié', long: 'Miércoles' },
  { day: 'THURSDAY', short: 'Jue', long: 'Jueves' },
  { day: 'FRIDAY', short: 'Vie', long: 'Viernes' },
  { day: 'SATURDAY', short: 'Sáb', long: 'Sábado' },
  { day: 'SUNDAY', short: 'Dom', long: 'Domingo' },
]

const PLURAL: Record<Day, string> = {
  MONDAY: 'lunes',
  TUESDAY: 'martes',
  WEDNESDAY: 'miércoles',
  THURSDAY: 'jueves',
  FRIDAY: 'viernes',
  SATURDAY: 'sábados',
  SUNDAY: 'domingos',
}

/** «sábados y domingos», «lunes, miércoles y viernes» o «todos los días». Siempre en orden de semana. */
export function summarizeDays(days: readonly Day[]): string {
  const names = DAYS.filter((d) => days.includes(d.day)).map((d) => PLURAL[d.day])
  if (names.length === 7) return 'todos los días'
  if (names.length <= 1) return names.join('')
  return `${names.slice(0, -1).join(', ')} y ${names[names.length - 1]}`
}

export interface Slot {
  day: Day
  open: string
  close: string
}

/** "Lun–Vie 08:00–12:00, 16:00–20:00 · Sáb 09:00–13:00": agrupa días consecutivos con el mismo horario. */
export function summarizeHours(slots: readonly Slot[]): string {
  const byDay = DAYS.map(({ day }) =>
    slots
      .filter((s) => s.day === day)
      .sort((a, b) => a.open.localeCompare(b.open))
      .map((s) => `${s.open}–${s.close}`)
      .join(', '),
  )
  const groups: string[] = []
  let i = 0
  while (i < DAYS.length) {
    if (!byDay[i]) {
      i++
      continue
    }
    let j = i
    while (j + 1 < DAYS.length && byDay[j + 1] === byDay[i]) j++
    const label = i === j ? DAYS[i].short : `${DAYS[i].short}–${DAYS[j].short}`
    groups.push(`${label} ${byDay[i]}`)
    i = j + 1
  }
  return groups.length ? groups.join(' · ') : 'Sin horario definido (cerrado)'
}

// --- Calendario semanal (las fechas son AAAA-MM-DD en la zona del lugar; se opera sobre el calendario, sin horas) ---

function parseDate(date: string): { y: number; m: number; d: number } {
  const [y, m, d] = date.split('-').map(Number)
  return { y, m, d }
}

export function addDays(date: string, days: number): string {
  const { y, m, d } = parseDate(date)
  const next = new Date(Date.UTC(y, m - 1, d + days))
  return `${next.getUTCFullYear()}-${pad(next.getUTCMonth() + 1)}-${pad(next.getUTCDate())}`
}

/** Posición del día de la semana (0 = lunes … 6 = domingo). */
export function weekdayIndex(date: string): number {
  const { y, m, d } = parseDate(date)
  return (new Date(Date.UTC(y, m - 1, d)).getUTCDay() + 6) % 7
}

/** Lunes de la semana a la que pertenece la fecha. */
export function mondayOf(date: string): string {
  const { y, m, d } = parseDate(date)
  const dow = new Date(Date.UTC(y, m - 1, d)).getUTCDay() // 0 = domingo
  return addDays(date, -((dow + 6) % 7))
}

export function minutesOf(time: string): number {
  const [h, m] = time.split(':').map(Number)
  return h * 60 + m
}

export function formatDate(date: string, options: Intl.DateTimeFormatOptions): string {
  const { y, m, d } = parseDate(date)
  return new Intl.DateTimeFormat('es-ES', { timeZone: 'UTC', ...options }).format(new Date(Date.UTC(y, m - 1, d, 12)))
}
