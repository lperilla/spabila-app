import { useState } from 'react'
import type { RecurrencePattern } from '@/domain/booking/model'
import { MAX_INTERVAL_WEEKS, MAX_OCCURRENCES, MIN_OCCURRENCES, recurrenceDates, recurrenceProblem } from '@/domain/booking/recurrence'
import { addDays, DAYS, weekdayIndex, type Day } from '@/domain/shared/time'

const clamp = (value: number, min: number, max: number, fallback: number) =>
  Math.min(max, Math.max(min, Math.floor(value) || fallback))

/**
 * Borrador de una serie al estilo «Periódico» de Outlook: cada N semanas, en uno o varios días, hasta una fecha o un
 * número de reservas. Mientras no se elija otra cosa, el día es el de la fecha de la reserva. Las fechas y el problema
 * salen del dominio (`recurrenceDates`), las mismas reglas que aplica el servidor.
 */
export function useRecurrenceDraft(date: string) {
  const [repeat, setRepeat] = useState(false)
  const [intervalWeeks, setIntervalWeeksRaw] = useState(1)
  const [chosenDays, setChosenDays] = useState<readonly Day[] | null>(null)
  const [endKind, setEndKind] = useState<'count' | 'until'>('count')
  const [occurrences, setOccurrencesRaw] = useState(4)
  const [chosenUntil, setUntil] = useState('')

  const days = chosenDays ?? [DAYS[weekdayIndex(date)].day]
  const until = chosenUntil || addDays(date, 12 * 7)
  const pattern: RecurrencePattern = {
    intervalWeeks,
    daysOfWeek: days,
    end: endKind === 'count' ? { kind: 'count', occurrences } : { kind: 'until', until },
  }
  const dates = repeat ? recurrenceDates(date, pattern) : []

  return {
    repeat,
    setRepeat,
    intervalWeeks,
    setIntervalWeeks: (value: number) => setIntervalWeeksRaw(clamp(value, 1, MAX_INTERVAL_WEEKS, 1)),
    days,
    /** Alterna un día; siempre queda al menos uno. */
    toggleDay: (day: Day) => {
      if (!days.includes(day)) setChosenDays([...days, day])
      else if (days.length > 1) setChosenDays(days.filter((d) => d !== day))
    },
    endKind,
    setEndKind,
    occurrences,
    setOccurrences: (value: number) => setOccurrencesRaw(clamp(value, MIN_OCCURRENCES, MAX_OCCURRENCES, MIN_OCCURRENCES)),
    until,
    setUntil,
    pattern,
    dates,
    problem: repeat ? recurrenceProblem(dates) : null,
  }
}

export type RecurrenceDraft = ReturnType<typeof useRecurrenceDraft>
