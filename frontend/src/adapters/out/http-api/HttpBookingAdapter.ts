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
} from '@/domain/booking/command'
import type { BusySlot, CalendarEntry, CreatedBooking, MyBooking, MyBookingSpace, Page, RecurrencePattern, SeriesPreview, UpcomingBooking } from '@/domain/booking/model'
import { asBookingColor } from '@/domain/booking/bookingColor'
import type { BookingPort } from '@/domain/booking/port/out/BookingPort'
import type {
  BusySlotDto,
  CalendarEntryDto,
  CreatedBookingDto,
  MyBookingDto,
  MyBookingSpaceDto,
  SeriesPatternDto,
  SeriesPreviewDto,
  MyBookingsPageDto,
  UpcomingBookingDto,
  UpcomingBookingsPageDto,
} from './dto'
import type { HttpClient } from './HttpClient'

const iso = (d: Date) => encodeURIComponent(d.toISOString())

const searchParams = (query: SearchMyBookingsQuery) => {
  const params = new URLSearchParams({ status: query.status, dir: query.newestFirst ? 'desc' : 'asc' })
  if (query.spaceId !== null) params.set('spaceId', String(query.spaceId))
  if (query.from) params.set('from', query.from.toISOString())
  if (query.to) params.set('to', query.to.toISOString())
  if (query.recurring !== null) params.set('recurring', String(query.recurring))
  if (query.text) params.set('q', query.text)
  params.set('page', String(query.page))
  params.set('size', String(query.size))
  return params
}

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

const patternBody = (pattern: RecurrencePattern) => ({
  intervalWeeks: pattern.intervalWeeks,
  daysOfWeek: pattern.daysOfWeek,
  occurrences: pattern.end.kind === 'count' ? pattern.end.occurrences : undefined,
  until: pattern.end.kind === 'until' ? pattern.end.until : undefined,
})

const toPreview = (d: SeriesPreviewDto): SeriesPreview => ({
  items: d.items.map((i) => ({
    bookingId: i.bookingId,
    start: i.start,
    end: i.end,
    state: i.state,
    code: i.code ?? undefined,
    skippable: i.skippable,
  })),
  hasConflicts: d.hasConflicts,
  hasBlockingConflicts: d.hasBlockingConflicts,
})

/** Adaptador de salida: implementa `BookingPort` contra la API REST de reservas. */
export class HttpBookingAdapter implements BookingPort {
  constructor(private readonly http: HttpClient) {}

  async create(command: CreateBookingCommand): Promise<CreatedBooking> {
    return toCreated(await this.http<CreatedBookingDto>('/api/bookings', 'POST', this.body(command)))
  }

  async createRecurring(command: CreateRecurringBookingCommand): Promise<readonly CreatedBooking[]> {
    const created = await this.http<CreatedBookingDto[]>('/api/bookings/recurring', 'POST', this.recurringBody(command))
    return created.map(toCreated)
  }

  async previewRecurring(command: CreateRecurringBookingCommand): Promise<SeriesPreview> {
    return toPreview(await this.http<SeriesPreviewDto>('/api/bookings/recurring/preview', 'POST', this.recurringBody(command)))
  }

  async previewSeriesUpdate(command: UpdateBookingSeriesCommand): Promise<SeriesPreview> {
    return toPreview(
      await this.http<SeriesPreviewDto>(`/api/bookings/${command.bookingId}/series/preview`, 'POST', this.seriesBody(command)),
    )
  }

  async getSeriesPattern(bookingId: number): Promise<RecurrencePattern | null> {
    const data = await this.http<SeriesPatternDto>(`/api/bookings/${bookingId}/series`)
    if (!data.pattern) return null
    return {
      intervalWeeks: data.pattern.intervalWeeks,
      daysOfWeek: data.pattern.daysOfWeek,
      end: { kind: 'until', until: data.pattern.until },
    }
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
    await this.http<unknown>(`/api/bookings/${command.bookingId}/series`, 'PUT', this.seriesBody(command))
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
    const data = await this.http<MyBookingsPageDto>(`/api/bookings/mine/search?${searchParams(query)}`)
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

  async searchAll(query: SearchBookingsQuery): Promise<Page<UpcomingBooking>> {
    const data = await this.http<UpcomingBookingsPageDto>(`/api/admin/bookings/search?${searchParams(query)}`)
    return { items: data.items.map(toUpcoming), page: data.page, size: data.size, total: data.total }
  }

  async listUpcoming(): Promise<readonly UpcomingBooking[]> {
    return (await this.http<UpcomingBookingDto[]>('/api/admin/bookings')).map(toUpcoming)
  }

  private recurringBody(command: CreateRecurringBookingCommand) {
    return { ...this.body(command), ...patternBody(command.pattern), conflictPolicy: command.conflictPolicy }
  }

  private seriesBody(command: UpdateBookingSeriesCommand) {
    return {
      ...this.body(command),
      scope: command.scope,
      pattern: command.pattern ? patternBody(command.pattern) : undefined,
      conflictPolicy: command.conflictPolicy,
    }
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
