import { useCallback, useEffect, useState } from 'react'
import type { Closure } from '@/domain/location/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useClosures(locationId: number) {
  const { listClosures } = useUseCases()
  const [closures, setClosures] = useState<readonly Closure[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  const reload = useCallback(() => {
    listClosures.execute(locationId).then(setClosures).catch(setError)
  }, [listClosures, locationId])

  useEffect(reload, [reload])

  return { closures, error, reload }
}
