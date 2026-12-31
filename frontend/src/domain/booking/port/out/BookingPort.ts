import type {
  CreateBookingCommand,
  CreateRecurringBookingCommand,
  ExtendBookingCommand,
  ListAgendaQuery,
  ListCalendarQuery,
  ListMyBookingSpacesQuery,
  SearchBookingsQuery,
  SearchMyBookingsQuery,
  UpdateBookingCommand,
  UpdateBookingSeriesCommand,
  UpdateBookingSeriesStyleCommand,
} from '../../command'
import type {
  BusySlot,
  CalendarEntry,
  CreatedBooking,
  MyBooking,
  MyBookingSpace,
  Page,
  RecurrencePattern,
  SeriesPreview,
  UpcomingBooking,
} from '../../model'

export interface BookingPort {
  create(command: CreateBookingCommand): Promise<CreatedBooking>
  createRecurring(command: CreateRecurringBookingCommand): Promise<readonly CreatedBooking[]>
  cancel(bookingId: number): Promise<void>
  cancelSeries(bookingId: number): Promise<void>
  finish(bookingId: number): Promise<void>
  extend(command: ExtendBookingCommand): Promise<void>
  update(command: UpdateBookingCommand): Promise<void>
  updateSeries(command: UpdateBookingSeriesCommand): Promise<void>
  previewRecurring(command: CreateRecurringBookingCommand): Promise<SeriesPreview>
  previewSeriesUpdate(command: UpdateBookingSeriesCommand): Promise<SeriesPreview>
  /** Patrón deducido de la serie de la reserva, o `null` si no se puede deducir. */
  getSeriesPattern(bookingId: number): Promise<RecurrencePattern | null>
  updateSeriesStyle(command: UpdateBookingSeriesStyleCommand): Promise<void>
  listMine(): Promise<readonly MyBooking[]>
  searchMine(query: SearchMyBookingsQuery): Promise<Page<MyBooking>>
  listMySpaces(query: ListMyBookingSpacesQuery): Promise<readonly MyBookingSpace[]>
  listCalendar(query: ListCalendarQuery): Promise<readonly CalendarEntry[]>
  listAgenda(query: ListAgendaQuery): Promise<readonly BusySlot[]>
  listUpcoming(): Promise<readonly UpcomingBooking[]>
  /** Una página de reservas de cualquier persona que cumplen los filtros (administración). */
  searchAll(query: SearchBookingsQuery): Promise<Page<UpcomingBooking>>
}
