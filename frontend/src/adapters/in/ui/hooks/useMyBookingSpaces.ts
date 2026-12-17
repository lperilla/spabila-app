import { useEffect, useRef, useState } from 'react'
import type { ListMyBookingSpacesQuery } from '@/domain/booking/command'
import type { MyBookingSpace } from '@/domain/booking/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/**
 * Salas con reservas propias que cumplen los filtros (sin contar la sala elegida). `null` mientras se calculan por
 * primera vez; después conserva las anteriores hasta que llegan las nuevas. `version` fuerza una nueva consulta.
 */
export function useMyBookingSpaces(query: ListMyBookingSpacesQuery, version: number) {
  const { listMyBookingSpaces } = useUseCases()
  const [spaces, setSpaces] = useState<readonly MyBookingSpace[] | null>(null)
  const key = JSON.stringify(query)
  const latest = useRef(query)
  latest.current = query

  useEffect(() => {
    let current = true
    listMyBookingSpaces
      .execute(latest.current)
      .then((result) => current && setSpaces(result))
      .catch(() => current && setSpaces((previous) => previous)) // sin opciones nuevas se mantienen las anteriores
    return () => {
      current = false
    }
  }, [listMyBookingSpaces, key, version])

  return spaces
}
