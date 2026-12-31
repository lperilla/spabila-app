import { useEffect, useRef, useState } from 'react'
import type { SearchBookingsQuery } from '@/domain/booking/command'
import type { Page, UpcomingBooking } from '@/domain/booking/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Una página de las reservas de administración. Conserva la anterior mientras llega la nueva. */
export function useBookingsSearch(query: SearchBookingsQuery) {
  const { searchBookings } = useUseCases()
  const [result, setResult] = useState<Page<UpcomingBooking> | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [loading, setLoading] = useState(true)

  // Las fechas son objetos nuevos en cada render: la clave estable evita consultas repetidas.
  const key = JSON.stringify(query)
  const latest = useRef(query)
  latest.current = query

  useEffect(() => {
    let current = true
    setLoading(true)
    searchBookings
      .execute(latest.current)
      .then((page) => {
        if (!current) return
        setResult(page)
        setError(null)
      })
      .catch((err) => current && setError(err))
      .finally(() => current && setLoading(false))
    return () => {
      current = false
    }
  }, [searchBookings, key])

  return { result, error, loading }
}
