import { useEffect, useState } from 'react'
import type { CatalogLocation } from '@/domain/location/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useCatalog() {
  const { listCatalog } = useUseCases()
  const [locations, setLocations] = useState<readonly CatalogLocation[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    listCatalog.execute().then(setLocations).catch(setError)
  }, [listCatalog])

  return { locations, error }
}
