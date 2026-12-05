import { useCallback, useEffect, useRef, useState } from 'react'
import type { SearchMyBookingsQuery } from '@/domain/booking/command'
import type { MyBooking, Page } from '@/domain/booking/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Una página de «Mis reservas». Conserva la anterior mientras llega la nueva (sin parpadeos al paginar). */
export function useMyBookingsSearch(query: SearchMyBookingsQuery) {
  const { searchMyBookings } = useUseCases()
  const [result, setResult] = useState<Page<MyBooking> | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [loading, setLoading] = useState(true)
  const [version, setVersion] = useState(0)

  // Las fechas son objetos nuevos en cada render: la clave estable evita consultas repetidas.
  const key = JSON.stringify(query)
  const latest = useRef(query)
  latest.current = query

  useEffect(() => {
    let current = true
    setLoading(true)
    searchMyBookings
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
  }, [searchMyBookings, key, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  return { result, error, loading, reload }
}
