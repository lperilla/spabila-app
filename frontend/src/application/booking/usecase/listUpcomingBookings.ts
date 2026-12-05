import type { ListUpcomingBookingsUseCase } from '@/domain/booking/port/in/ListUpcomingBookingsUseCase'
import type { BookingPort } from '@/domain/booking/port/out/BookingPort'

export const listUpcomingBookingsUseCase = (bookings: BookingPort): ListUpcomingBookingsUseCase => ({
  execute: () => bookings.listUpcoming(),
})
