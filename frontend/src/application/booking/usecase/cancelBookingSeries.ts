import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { CancelBookingSeriesUseCase } from '@/domain/booking/port/in/CancelBookingSeriesUseCase'

export const cancelBookingSeriesUseCase = (bookings: BookingPort): CancelBookingSeriesUseCase => ({
  execute: (bookingId) => bookings.cancelSeries(bookingId),
})
