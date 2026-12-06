import { useCallback, useEffect, useState } from 'react'
import type { RecurringClosure } from '@/domain/location/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useRecurringClosures(locationId: number) {
  const { listRecurringClosures } = useUseCases()
  const [closures, setClosures] = useState<readonly RecurringClosure[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  const reload = useCallback(() => {
    listRecurringClosures.execute(locationId).then(setClosures).catch(setError)
  }, [listRecurringClosures, locationId])

  useEffect(reload, [reload])

  return { closures, error, reload }
}
