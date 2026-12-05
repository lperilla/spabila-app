import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { ExtendBookingUseCase } from '@/domain/booking/port/in/ExtendBookingUseCase'

export const extendBookingUseCase = (bookings: BookingPort): ExtendBookingUseCase => ({
  execute: (command) => bookings.extend(command),
})
