import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { UpdateBookingUseCase } from '@/domain/booking/port/in/UpdateBookingUseCase'

export const updateBookingUseCase = (bookings: BookingPort): UpdateBookingUseCase => ({
  execute: (command) => bookings.update(command),
})
