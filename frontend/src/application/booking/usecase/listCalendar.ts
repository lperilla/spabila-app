import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { ListCalendarUseCase } from '@/domain/booking/port/in/ListCalendarUseCase'

export const listCalendarUseCase = (bookings: BookingPort): ListCalendarUseCase => ({
  execute: (query) => bookings.listCalendar(query),
})
