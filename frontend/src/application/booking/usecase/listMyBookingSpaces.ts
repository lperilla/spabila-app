import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { ListMyBookingSpacesUseCase } from '@/domain/booking/port/in/ListMyBookingSpacesUseCase'

export const listMyBookingSpacesUseCase = (bookings: BookingPort): ListMyBookingSpacesUseCase => ({
  execute: (query) => bookings.listMySpaces(query),
})
