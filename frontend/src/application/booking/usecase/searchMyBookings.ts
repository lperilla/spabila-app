import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { SearchMyBookingsUseCase } from '@/domain/booking/port/in/SearchMyBookingsUseCase'

export const searchMyBookingsUseCase = (bookings: BookingPort): SearchMyBookingsUseCase => ({
  execute: (query) => bookings.searchMine(query),
})
