import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { ListMyBookingsUseCase } from '@/domain/booking/port/in/ListMyBookingsUseCase'

export const listMyBookingsUseCase = (bookings: BookingPort): ListMyBookingsUseCase => ({
  execute: () => bookings.listMine(),
})
