import { useEffect, useState } from 'react'
import type { CatalogClosure } from '@/domain/location/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

const NONE: readonly CatalogClosure[] = []

/**
 * Cierres puntuales de un lugar (festivos, obras) para pintarlos y no ofrecer esas horas.
 * Si no se pueden leer, el calendario sigue funcionando: el servidor rechaza igualmente una reserva en un cierre.
 */
export function useCatalogClosures(locationId: number | null): readonly CatalogClosure[] {
  const { listCatalogClosures } = useUseCases()
  const [loaded, setLoaded] = useState<{ locationId: number; closures: readonly CatalogClosure[] } | null>(null)

  useEffect(() => {
    if (locationId === null) return
    let cancelled = false
    listCatalogClosures
      .execute(locationId)
      .then((closures) => !cancelled && setLoaded({ locationId, closures }))
      .catch(() => !cancelled && setLoaded({ locationId, closures: NONE }))
    return () => {
      cancelled = true
    }
  }, [listCatalogClosures, locationId])

  return loaded?.locationId === locationId ? loaded.closures : NONE
}
