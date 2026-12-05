import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type { ListAgendaUseCase } from '@/domain/booking/port/in/ListAgendaUseCase'

export const listAgendaUseCase = (bookings: BookingPort): ListAgendaUseCase => ({
  execute: (query) => bookings.listAgenda(query),
})
