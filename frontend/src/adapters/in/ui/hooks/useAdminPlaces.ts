import { useCallback, useEffect, useState } from 'react'
import type { ManagedLocation } from '@/domain/location/model'
import type { ManagedSpace } from '@/domain/space/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Lugares y salas para administrar. Se cargan juntos: la pantalla los muestra anidados. */
export function useAdminPlaces() {
  const { listLocations, listSpaces } = useUseCases()
  const [locations, setLocations] = useState<readonly ManagedLocation[] | null>(null)
  const [spaces, setSpaces] = useState<readonly ManagedSpace[]>([])
  const [error, setError] = useState<unknown>(null)

  const reload = useCallback(() => {
    Promise.all([listLocations.execute(), listSpaces.execute()])
      .then(([l, s]) => {
        setLocations(l)
        setSpaces(s)
      })
      .catch(setError)
  }, [listLocations, listSpaces])

  useEffect(reload, [reload])

  return { locations, spaces, error, reload }
}
