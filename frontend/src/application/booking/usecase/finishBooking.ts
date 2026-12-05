import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { FinishBookingUseCase } from '@/domain/booking/port/in/FinishBookingUseCase'

export const finishBookingUseCase = (bookings: BookingPort): FinishBookingUseCase => ({
  execute: (bookingId) => bookings.finish(bookingId),
})
