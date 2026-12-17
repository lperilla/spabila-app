import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { GetBookingSeriesPatternUseCase } from '@/domain/booking/port/in/GetBookingSeriesPatternUseCase'

export const getBookingSeriesPatternUseCase = (bookings: BookingPort): GetBookingSeriesPatternUseCase => ({
  execute: (bookingId) => bookings.getSeriesPattern(bookingId),
})
