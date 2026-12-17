import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { PreviewBookingSeriesUpdateUseCase } from '@/domain/booking/port/in/PreviewBookingSeriesUpdateUseCase'

export const previewBookingSeriesUpdateUseCase = (bookings: BookingPort): PreviewBookingSeriesUpdateUseCase => ({
  execute: (command) => bookings.previewSeriesUpdate(command),
})
