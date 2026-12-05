import type {
  CreateBookingCommand,
  CreateRecurringBookingCommand,
  ExtendBookingCommand,
  ListAgendaQuery,
  ListCalendarQuery,
  UpdateBookingCommand,
} from '../../command'
import type { BusySlot, CalendarEntry, CreatedBooking, MyBooking, UpcomingBooking } from '../../model'

export interface BookingPort {
  create(command: CreateBookingCommand): Promise<CreatedBooking>
  createRecurring(command: CreateRecurringBookingCommand): Promise<readonly CreatedBooking[]>
  cancel(bookingId: number): Promise<void>
  cancelSeries(bookingId: number): Promise<void>
  finish(bookingId: number): Promise<void>
  extend(command: ExtendBookingCommand): Promise<void>
  update(command: UpdateBookingCommand): Promise<void>
  listMine(): Promise<readonly MyBooking[]>
  listCalendar(query: ListCalendarQuery): Promise<readonly CalendarEntry[]>
  listAgenda(query: ListAgendaQuery): Promise<readonly BusySlot[]>
  listUpcoming(): Promise<readonly UpcomingBooking[]>
}
