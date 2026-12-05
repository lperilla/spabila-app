import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { CreateRecurringBookingUseCase } from '@/domain/booking/port/in/CreateRecurringBookingUseCase'

export const createRecurringBookingUseCase = (bookings: BookingPort): CreateRecurringBookingUseCase => ({
  execute: (command) => bookings.createRecurring(command),
})
