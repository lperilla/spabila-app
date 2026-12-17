import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { PreviewRecurringBookingUseCase } from '@/domain/booking/port/in/PreviewRecurringBookingUseCase'

export const previewRecurringBookingUseCase = (bookings: BookingPort): PreviewRecurringBookingUseCase => ({
  execute: (command) => bookings.previewRecurring(command),
})
