import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { UpdateBookingSeriesUseCase } from '@/domain/booking/port/in/UpdateBookingSeriesUseCase'

export const updateBookingSeriesUseCase = (bookings: BookingPort): UpdateBookingSeriesUseCase => ({
  execute: (command) => bookings.updateSeries(command),
})
