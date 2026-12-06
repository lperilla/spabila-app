import { useEffect, useState } from 'react'
import type { CatalogRecurringClosure } from '@/domain/location/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

const NONE: readonly CatalogRecurringClosure[] = []

/**
 * Cierres semanales en una franja horaria (hora de comida, fines de semana…) para pintarlos y no ofrecer esas horas.
 * Si no se pueden leer, el calendario sigue funcionando: el servidor rechaza igualmente una reserva en un cierre.
 */
export function useCatalogRecurringClosures(locationId: number | null): readonly CatalogRecurringClosure[] {
  const { listCatalogRecurringClosures } = useUseCases()
  const [loaded, setLoaded] = useState<{ locationId: number; closures: readonly CatalogRecurringClosure[] } | null>(null)

  useEffect(() => {
    if (locationId === null) return
    let cancelled = false
    listCatalogRecurringClosures
      .execute(locationId)
      .then((closures) => !cancelled && setLoaded({ locationId, closures }))
      .catch(() => !cancelled && setLoaded({ locationId, closures: NONE }))
    return () => {
      cancelled = true
    }
  }, [listCatalogRecurringClosures, locationId])

  return loaded?.locationId === locationId ? loaded.closures : NONE
}
