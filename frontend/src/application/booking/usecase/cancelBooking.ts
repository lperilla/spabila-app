import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { CancelBookingUseCase } from '@/domain/booking/port/in/CancelBookingUseCase'

export const cancelBookingUseCase = (bookings: BookingPort): CancelBookingUseCase => ({
  execute: (bookingId) => bookings.cancel(bookingId),
})
