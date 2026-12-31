import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { SearchBookingsUseCase } from '@/domain/booking/port/in/SearchBookingsUseCase'

export const searchBookingsUseCase = (bookings: BookingPort): SearchBookingsUseCase => ({
  execute: (query) => bookings.searchAll(query),
})
