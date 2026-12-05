import { useEffect, useState } from 'react'
import type { CalendarEntry } from '@/domain/booking/model'
import { addDays, zonedInstant } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

interface Params {
  locationId: number | null
  timezone: string
  /** `null` = todas las salas. */
  spaceId: number | null
  /** Primer día visible (AAAA-MM-DD, en la zona del lugar) y cuántos días se piden. */
  firstDate: string
  days: number
  /** Cambia para forzar una recarga tras reservar o cancelar. */
  reloadKey: number
}

/** Reservas del calendario del lugar. Si falla, conserva las anteriores y expone el error hasta la siguiente carga correcta. */
export function useCalendar({ locationId, timezone, spaceId, firstDate, days, reloadKey }: Params) {
  const { listCalendar } = useUseCases()
  const [entries, setEntries] = useState<readonly CalendarEntry[]>([])
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    if (locationId === null) return
    let cancelled = false
    const from = zonedInstant(firstDate, '00:00', timezone)
    const to = zonedInstant(addDays(firstDate, days), '00:00', timezone)
    listCalendar
      .execute({ locationId, spaceId, from, to })
      .then((data) => {
        if (!cancelled) {
          setEntries(data)
          setError(null)
        }
      })
      .catch((err) => !cancelled && setError(err))
    return () => {
      cancelled = true
    }
  }, [listCalendar, locationId, timezone, spaceId, firstDate, days, reloadKey])

  return { entries, error }
}
