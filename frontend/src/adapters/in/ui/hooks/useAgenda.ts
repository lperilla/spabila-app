import { useEffect, useState } from 'react'
import type { BusySlot } from '@/domain/booking/model'
import { dayRange } from '@/domain/shared/time'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

/** Tramos ocupados de una sala en un día (AAAA-MM-DD en la zona del lugar). Si falla, se muestra libre. */
export function useAgenda(spaceId: number | undefined, date: string, timezone: string, reloadKey: number) {
  const { listAgenda } = useUseCases()
  const [busySlots, setBusySlots] = useState<readonly BusySlot[]>([])

  useEffect(() => {
    if (!date || spaceId === undefined) return
    const { from, to } = dayRange(date, timezone)
    listAgenda
      .execute({ spaceId, from, to })
      .then(setBusySlots)
      .catch(() => setBusySlots([]))
  }, [listAgenda, spaceId, date, timezone, reloadKey])

  return busySlots
}
