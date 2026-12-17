import type {
  CreateBookingCommand,
  CreateRecurringBookingCommand,
  ExtendBookingCommand,
  ListAgendaQuery,
  ListCalendarQuery,
  ListMyBookingSpacesQuery,
  SearchMyBookingsQuery,
  UpdateBookingCommand,
  UpdateBookingSeriesCommand,
  UpdateBookingSeriesStyleCommand,
} from '@/domain/booking/command'
import type { BusySlot, CalendarEntry, CreatedBooking, MyBooking, MyBookingSpace, Page, UpcomingBooking } from '@/domain/booking/model'
import { asBookingColor } from '@/domain/booking/bookingColor'
import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type {
  BusySlotDto,
  CalendarEntryDto,
  CreatedBookingDto,
  MyBookingDto,
  MyBookingSpaceDto,
  MyBookingsPageDto,
  UpcomingBookingDto,
} from './dto'
import type { HttpClient } from './HttpClient'

const iso = (d: Date) => encodeURIComponent(d.toISOString())

const toMyBooking = (d: MyBookingDto): MyBooking => ({
  id: d.id,
  spaceId: d.spaceId,
  spaceName: d.spaceName,
  locationId: d.locationId,
  locationName: d.locationName,
  timezone: d.timezone,
  start: d.start,
  end: d.end,
  reason: d.reason,
  recurring: d.recurring,
  status: d.status,
  color: asBookingColor(d.color),
  emoji: d.emoji ?? undefined,
})

// Mapeo explícito campo a campo: si la API añadiera datos de otras personas (correo…), no llegarían a la UI.
const toCalendarEntry = (d: CalendarEntryDto): CalendarEntry => ({
  id: d.id,
  spaceId: d.spaceId,
  start: d.start,
  end: d.end,
  manageable: d.manageable,
  bookedBy: d.bookedBy,
  reason: d.reason,
  recurring: d.recurring,
  color: asBookingColor(d.color),
  emoji: d.emoji ?? undefined,
})

const toUpcoming = (d: UpcomingBookingDto): UpcomingBooking => ({
  id: d.id,
  userEmail: d.userEmail,
  userName: d.userName,
  spaceName: d.spaceName,
  locationName: d.locationName,
  start: d.start,
  end: d.end,
  reason: d.reason,
  color: asBookingColor(d.color),
  emoji: d.emoji ?? undefined,
})

const toBusySlot = (d: BusySlotDto): BusySlot => ({ start: d.start, end: d.end })
const toCreated = (d: CreatedBookingDto): CreatedBooking => ({ id: d.id })

/** Adaptador de salida: implementa `BookingPort` contra la API REST de reservas. */
export class HttpBookingAdapter implements BookingPort {
  constructor(private readonly http: HttpClient) {}

  async create(command: CreateBookingCommand): Promise<CreatedBooking> {
    return toCreated(await this.http<CreatedBookingDto>('/api/bookings', 'POST', this.body(command)))
  }

  async createRecurring(command: CreateRecurringBookingCommand): Promise<readonly CreatedBooking[]> {
    const { pattern } = command
    const created = await this.http<CreatedBookingDto[]>('/api/bookings/recurring', 'POST', {
      ...this.body(command),
      intervalWeeks: pattern.intervalWeeks,
      daysOfWeek: pattern.daysOfWeek,
      occurrences: pattern.end.kind === 'count' ? pattern.end.occurrences : undefined,
      until: pattern.end.kind === 'until' ? pattern.end.until : undefined,
    })
    return created.map(toCreated)
  }

  async cancel(bookingId: number): Promise<void> {
    await this.http<unknown>(`/api/bookings/${bookingId}/cancel`, 'POST')
  }

  async cancelSeries(bookingId: number): Promise<void> {
    await this.http<unknown>(`/api/bookings/${bookingId}/cancel-series`, 'POST')
  }

  async finish(bookingId: number): Promise<void> {
    await this.http<unknown>(`/api/bookings/${bookingId}/finish`, 'POST')
  }

  async extend(command: ExtendBookingCommand): Promise<void> {
    await this.http<unknown>(`/api/bookings/${command.bookingId}/extend`, 'POST', { end: command.end.toISOString() })
  }

  async update(command: UpdateBookingCommand): Promise<void> {
    await this.http<unknown>(`/api/bookings/${command.bookingId}`, 'PUT', this.body(command))
  }

  async updateSeries(command: UpdateBookingSeriesCommand): Promise<void> {
    await this.http<unknown>(`/api/bookings/${command.bookingId}/series`, 'PUT', {
      ...this.body(command),
      scope: command.scope,
    })
  }

  async updateSeriesStyle(command: UpdateBookingSeriesStyleCommand): Promise<void> {
    await this.http<unknown>(`/api/bookings/${command.bookingId}/series-style`, 'PUT', {
      reason: command.reason || undefined,
      color: command.color ?? null,
      emoji: command.emoji ?? null,
    })
  }

  async listMine(): Promise<readonly MyBooking[]> {
    return (await this.http<MyBookingDto[]>('/api/bookings/mine')).map(toMyBooking)
  }

  async searchMine(query: SearchMyBookingsQuery): Promise<Page<MyBooking>> {
    const params = new URLSearchParams({ status: query.status, dir: query.newestFirst ? 'desc' : 'asc' })
    if (query.spaceId !== null) params.set('spaceId', String(query.spaceId))
    if (query.from) params.set('from', query.from.toISOString())
    if (query.to) params.set('to', query.to.toISOString())
    if (query.recurring !== null) params.set('recurring', String(query.recurring))
    if (query.text) params.set('q', query.text)
    params.set('page', String(query.page))
    params.set('size', String(query.size))
    const data = await this.http<MyBookingsPageDto>(`/api/bookings/mine/search?${params}`)
    return { items: data.items.map(toMyBooking), page: data.page, size: data.size, total: data.total }
  }

  async listMySpaces(query: ListMyBookingSpacesQuery): Promise<readonly MyBookingSpace[]> {
    const params = new URLSearchParams({ status: query.status })
    if (query.from) params.set('from', query.from.toISOString())
    if (query.to) params.set('to', query.to.toISOString())
    if (query.recurring !== null) params.set('recurring', String(query.recurring))
    if (query.text) params.set('q', query.text)
    return await this.http<MyBookingSpaceDto[]>(`/api/bookings/mine/spaces?${params}`)
  }

  async listCalendar(query: ListCalendarQuery): Promise<readonly CalendarEntry[]> {
    const space = query.spaceId ? `&spaceId=${query.spaceId}` : ''
    const data = await this.http<CalendarEntryDto[]>(
      `/api/bookings/calendar?locationId=${query.locationId}${space}&from=${iso(query.from)}&to=${iso(query.to)}`,
    )
    return data.map(toCalendarEntry)
  }

  async listAgenda(query: ListAgendaQuery): Promise<readonly BusySlot[]> {
    const data = await this.http<BusySlotDto[]>(
      `/api/bookings/agenda?spaceId=${query.spaceId}&from=${iso(query.from)}&to=${iso(query.to)}`,
    )
    return data.map(toBusySlot)
  }

  async listUpcoming(): Promise<readonly UpcomingBooking[]> {
    return (await this.http<UpcomingBookingDto[]>('/api/admin/bookings')).map(toUpcoming)
  }

  private body(command: CreateBookingCommand) {
    return {
      spaceId: command.spaceId,
      start: command.start.toISOString(),
      end: command.end.toISOString(),
      reason: command.reason || undefined,
      color: command.color ?? null,
      emoji: command.emoji ?? null,
    }
  }
}
