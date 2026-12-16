import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { UpdateBookingSeriesStyleUseCase } from '@/domain/booking/port/in/UpdateBookingSeriesStyleUseCase'

export const updateBookingSeriesStyleUseCase = (bookings: BookingPort): UpdateBookingSeriesStyleUseCase => ({
  execute: (command) => bookings.updateSeriesStyle(command),
})
