import { useEffect, useState } from 'react'
import type { UpcomingBooking } from '@/domain/booking/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

export function useUpcomingBookings() {
  const { listUpcomingBookings } = useUseCases()
  const [bookings, setBookings] = useState<readonly UpcomingBooking[] | null>(null)
  const [error, setError] = useState<unknown>(null)

  useEffect(() => {
    listUpcomingBookings.execute().then(setBookings).catch(setError)
  }, [listUpcomingBookings])

  return { bookings, error }
}
