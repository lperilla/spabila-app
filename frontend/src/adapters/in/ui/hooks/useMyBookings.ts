import { useCallback, useEffect, useState } from 'react'
import type { MyBooking } from '@/domain/booking/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useMyBookings() {
  const { listMyBookings } = useUseCases()
  const [bookings, setBookings] = useState<readonly MyBooking[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  const reload = useCallback(() => {
    listMyBookings.execute().then(setBookings).catch(setError)
  }, [listMyBookings])

  useEffect(reload, [reload])

  return { bookings, error, reload }
}
