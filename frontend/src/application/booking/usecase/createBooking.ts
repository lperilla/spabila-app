import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { CreateBookingUseCase } from '@/domain/booking/port/in/CreateBookingUseCase'

export const createBookingUseCase = (bookings: BookingPort): CreateBookingUseCase => ({
  execute: (command) => bookings.create(command),
})
