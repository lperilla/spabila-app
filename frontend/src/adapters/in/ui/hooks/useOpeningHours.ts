import { useEffect, useState } from 'react'
import type { Slot } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useOpeningHours(locationId: number) {
  const { getOpeningHours } = useUseCases()
  const [slots, setSlots] = useState<readonly Slot[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    getOpeningHours.execute(locationId).then(setSlots).catch(setError)
  }, [getOpeningHours, locationId])

  return { slots, error }
}
