import { describe, expect, it, vi } from 'vitest'
import { HttpBookingAdapter } from './HttpBookingAdapter'

const start = new Date('2026-12-04T20:00:00.000Z')
const end = new Date('2026-12-04T20:30:00.000Z')

function adapterWith(response: unknown = null) {
  const http = vi.fn().mockResolvedValue(response)
  return { http, adapter: new HttpBookingAdapter(http as never) }
}

describe('HttpBookingAdapter: contrato con la API (mismas peticiones que antes de migrar)', () => {
  it('create: POST /api/bookings con fechas ISO y motivo omitido si está vacío', async () => {
    const { http, adapter } = adapterWith({ id: 9 })
    expect(await adapter.create({ spaceId: 2, start, end, reason: '' })).toEqual({ id: 9 })
    expect(http).toHaveBeenCalledWith('/api/bookings', 'POST', {
      spaceId: 2,
      start: start.toISOString(),
      end: end.toISOString(),
      reason: undefined,
      color: null,
      emoji: null,
    })
  })

  it('createRecurring (por número de reservas): POST /api/bookings/recurring con el patrón', async () => {
    const { http, adapter } = adapterWith([{ id: 1 }, { id: 2 }])
    const pattern = { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'count', occurrences: 2 } } as const
    expect(await adapter.createRecurring({ spaceId: 2, start, end, reason: 'Catequesis', pattern })).toEqual([
      { id: 1 },
      { id: 2 },
    ])
    expect(http).toHaveBeenCalledWith('/api/bookings/recurring', 'POST', {
      spaceId: 2,
      start: start.toISOString(),
      end: end.toISOString(),
      reason: 'Catequesis',
      color: null,
      emoji: null,
      intervalWeeks: 1,
      daysOfWeek: [],
      occurrences: 2,
      until: undefined,
    })
  })

  it('createRecurring (hasta una fecha, varios días, cada 2 semanas): envía until y no occurrences', async () => {
    const { http, adapter } = adapterWith([{ id: 1 }])
    const pattern = {
      intervalWeeks: 2,
      daysOfWeek: ['MONDAY', 'FRIDAY'],
      end: { kind: 'until', until: '2027-03-01' },
    } as const
    await adapter.createRecurring({ spaceId: 2, start, end, pattern })
    expect(http).toHaveBeenCalledWith('/api/bookings/recurring', 'POST', {
      spaceId: 2,
      start: start.toISOString(),
      end: end.toISOString(),
      reason: undefined,
      color: null,
      emoji: null,
      intervalWeeks: 2,
      daysOfWeek: ['MONDAY', 'FRIDAY'],
      occurrences: undefined,
      until: '2027-03-01',
    })
  })

  it.each([
    ['cancel', '/api/bookings/7/cancel'],
    ['cancelSeries', '/api/bookings/7/cancel-series'],
    ['finish', '/api/bookings/7/finish'],
  ] as const)('%s: POST %s', async (method, path) => {
    const { http, adapter } = adapterWith()
    await adapter[method](7)
    expect(http).toHaveBeenCalledWith(path, 'POST')
  })

  it('extend: POST /api/bookings/{id}/extend con el nuevo fin', async () => {
    const { http, adapter } = adapterWith()
    await adapter.extend({ bookingId: 7, end })
    expect(http).toHaveBeenCalledWith('/api/bookings/7/extend', 'POST', { end: end.toISOString() })
  })

  it('listCalendar: parámetros codificados y spaceId solo si hay sala', async () => {
    const { http, adapter } = adapterWith([])
    await adapter.listCalendar({ locationId: 1, spaceId: null, from: start, to: end })
    expect(http).toHaveBeenLastCalledWith(
      `/api/bookings/calendar?locationId=1&from=${encodeURIComponent(start.toISOString())}&to=${encodeURIComponent(end.toISOString())}`,
    )
    await adapter.listCalendar({ locationId: 1, spaceId: 3, from: start, to: end })
    expect(http.mock.calls[1][0]).toContain('?locationId=1&spaceId=3&from=')
  })

  it('listAgenda: GET /api/bookings/agenda', async () => {
    const { http, adapter } = adapterWith([])
    await adapter.listAgenda({ spaceId: 3, from: start, to: end })
    expect(http).toHaveBeenCalledWith(
      `/api/bookings/agenda?spaceId=3&from=${encodeURIComponent(start.toISOString())}&to=${encodeURIComponent(end.toISOString())}`,
    )
  })

  it('listMine: GET /api/bookings/mine y mapea los campos', async () => {
    const dto = {
      id: 1, spaceId: 2, spaceName: 'Sala', locationId: 4, locationName: 'Templo', timezone: 'Europe/Madrid',
      start: '2026-12-04T20:00:00Z', end: '2026-12-04T21:00:00Z', reason: 'Misa', recurring: true,
      status: 'CONFIRMED',
    }
    const { http, adapter } = adapterWith([dto])
    expect(await adapter.listMine()).toEqual([dto])
    expect(http).toHaveBeenCalledWith('/api/bookings/mine')
  })

  const search = {
    status: 'UPCOMING' as const, spaceId: null, from: null, to: null, recurring: null,
    text: '', newestFirst: false, page: 0, size: 10,
  }
  const dto = {
    id: 1, spaceId: 2, spaceName: 'Sala', locationId: 4, locationName: 'Templo', timezone: 'Europe/Madrid',
    start: '2026-12-04T20:00:00Z', end: '2026-12-04T21:00:00Z', reason: 'Misa', recurring: false,
    status: 'CANCELLED',
  }

  it('searchMine: sin filtros pide solo estado, orden y paginación, y mapea la página', async () => {
    const { http, adapter } = adapterWith({ items: [dto], page: 0, size: 10, total: 1 })
    expect(await adapter.searchMine(search)).toEqual({ items: [dto], page: 0, size: 10, total: 1 })
    expect(http).toHaveBeenCalledWith('/api/bookings/mine/search?status=UPCOMING&dir=asc&page=0&size=10')
  })

  it('searchMine: envía sala, fechas ISO, tipo, texto y orden descendente', async () => {
    const { http, adapter } = adapterWith({ items: [], page: 2, size: 25, total: 0 })
    await adapter.searchMine({
      status: 'ALL', spaceId: 3, from: new Date('2026-12-01T00:00:00Z'), to: new Date('2026-12-31T23:00:00Z'),
      recurring: true, text: 'coro & más', newestFirst: true, page: 2, size: 25,
    })
    expect(http).toHaveBeenCalledWith(
      '/api/bookings/mine/search?status=ALL&dir=desc&spaceId=3' +
        '&from=2026-12-01T00%3A00%3A00.000Z&to=2026-12-31T23%3A00%3A00.000Z' +
        '&recurring=true&q=coro+%26+m%C3%A1s&page=2&size=25',
    )
  })

  it('searchMine: recurring=false (solo sueltas) se envía y no se confunde con «todas»', async () => {
    const { http, adapter } = adapterWith({ items: [], page: 0, size: 10, total: 0 })
    await adapter.searchMine({ ...search, recurring: false })
    expect(http.mock.calls[0][0]).toContain('&recurring=false&')
  })
})

describe('búsqueda de administración', () => {
  it('searchAll: pide /api/admin/bookings/search con los mismos filtros y mapea la página', async () => {
    const item = { id: 4, userEmail: 'a@b.c', userName: 'Ana', spaceName: 'Sala', locationName: 'Templo', start: 's', end: 'e' }
    const { http, adapter } = adapterWith({ items: [item], page: 1, size: 25, total: 31 })
    const page = await adapter.searchAll({
      status: 'UPCOMING', spaceId: 3, from: null, to: null, recurring: null, text: 'yoga', newestFirst: false, page: 1, size: 25,
    })
    expect(http).toHaveBeenCalledWith('/api/admin/bookings/search?status=UPCOMING&dir=asc&spaceId=3&q=yoga&page=1&size=25')
    expect(page).toMatchObject({ page: 1, size: 25, total: 31 })
    expect(page.items[0]).toMatchObject({ id: 4, userName: 'Ana', locationName: 'Templo' })
  })
})

describe('modificar una reserva', () => {
  it('update: PUT /api/bookings/{id} con sala, fechas ISO y motivo omitido si está vacío', async () => {
    const { http, adapter } = adapterWith(null)
    await adapter.update({ bookingId: 7, spaceId: 3, start, end, reason: '' })
    expect(http).toHaveBeenCalledWith('/api/bookings/7', 'PUT', {
      spaceId: 3,
      start: start.toISOString(),
      end: end.toISOString(),
      reason: undefined,
      color: null,
      emoji: null,
    })
  })

  it('update: color y emoji viajan en el cuerpo y su ausencia se envía como null (quitar)', async () => {
    const { http, adapter } = adapterWith(null)
    await adapter.update({ bookingId: 7, spaceId: 3, start, end, reason: 'Coro', color: 'rose', emoji: '👨‍👩‍👧' })
    expect(http.mock.calls[0][2]).toMatchObject({ color: 'rose', emoji: '👨‍👩‍👧' })
    await adapter.update({ bookingId: 7, spaceId: 3, start, end, reason: 'Coro' })
    expect(http.mock.calls[1][2]).toMatchObject({ color: null, emoji: null })
  })

  it('updateSeriesStyle: PUT /api/bookings/{id}/series-style con motivo, color y emoji (ausentes = null)', async () => {
    const { http, adapter } = adapterWith(null)
    await adapter.updateSeriesStyle({ bookingId: 7, reason: 'Yoga', color: 'teal', emoji: '🧘' })
    expect(http).toHaveBeenCalledWith('/api/bookings/7/series-style', 'PUT', { reason: 'Yoga', color: 'teal', emoji: '🧘' })
    await adapter.updateSeriesStyle({ bookingId: 7, reason: '' })
    expect(http.mock.calls[1][2]).toEqual({ reason: undefined, color: null, emoji: null })
  })

  it('updateSeries: PUT /api/bookings/{id}/series con el alcance explícito y los campos de la reserva', async () => {
    const { http, adapter } = adapterWith(null)
    await adapter.updateSeries({
      bookingId: 7,
      scope: 'THIS_AND_FOLLOWING',
      spaceId: 2,
      start,
      end,
      reason: 'Yoga',
      color: 'teal',
      emoji: '🧘',
    })
    expect(http).toHaveBeenCalledWith('/api/bookings/7/series', 'PUT', {
      scope: 'THIS_AND_FOLLOWING',
      spaceId: 2,
      start: start.toISOString(),
      end: end.toISOString(),
      reason: 'Yoga',
      color: 'teal',
      emoji: '🧘',
    })
  })

  it('listMySpaces: GET /api/bookings/mine/spaces con los filtros, sin sala, orden ni página', async () => {
    const rows = [{ spaceId: 3, spaceName: 'Sala 3', locationId: 1, locationName: 'Templo' }]
    const { http, adapter } = adapterWith(rows)
    const result = await adapter.listMySpaces({ status: 'PAST', from: null, to: null, recurring: true, text: 'yoga' })
    expect(http).toHaveBeenCalledWith('/api/bookings/mine/spaces?status=PAST&recurring=true&q=yoga')
    expect(result).toEqual(rows)
  })

  it('updateSeries envía el patrón nuevo y la política de conflictos', async () => {
    const { http, adapter } = adapterWith(null)
    await adapter.updateSeries({
      bookingId: 7,
      scope: 'THIS_AND_FOLLOWING',
      spaceId: 2,
      start,
      end,
      pattern: { intervalWeeks: 2, daysOfWeek: ['MONDAY', 'FRIDAY'], end: { kind: 'count', occurrences: 6 } },
      conflictPolicy: 'SKIP_CONFLICTS',
    })
    expect(http.mock.calls[0][2]).toMatchObject({
      scope: 'THIS_AND_FOLLOWING',
      conflictPolicy: 'SKIP_CONFLICTS',
      pattern: { intervalWeeks: 2, daysOfWeek: ['MONDAY', 'FRIDAY'], occurrences: 6, until: undefined },
    })
  })

  it('previewRecurring y previewSeriesUpdate: POST a su vista previa y mapea las fechas', async () => {
    const dto = {
      items: [{ bookingId: null, start: '2030-01-01T10:00:00Z', end: '2030-01-01T11:00:00Z', state: 'CONFLICT', code: 'SLOT_UNAVAILABLE', skippable: true }],
      hasConflicts: true,
      hasBlockingConflicts: false,
    }
    const { http, adapter } = adapterWith(dto)
    const pattern = { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'count', occurrences: 3 } } as const
    const preview = await adapter.previewRecurring({ spaceId: 2, start, end, pattern })
    expect(http.mock.calls[0][0]).toBe('/api/bookings/recurring/preview')
    expect(http.mock.calls[0][1]).toBe('POST')
    expect(preview.items[0]).toMatchObject({ bookingId: null, state: 'CONFLICT', code: 'SLOT_UNAVAILABLE', skippable: true })
    expect(preview.hasConflicts).toBe(true)
    await adapter.previewSeriesUpdate({ bookingId: 9, scope: 'ENTIRE_SERIES', spaceId: 2, start, end })
    expect(http.mock.calls[1][0]).toBe('/api/bookings/9/series/preview')
  })

  it('getSeriesPattern: GET /api/bookings/{id}/series; sin patrón devuelve null', async () => {
    const withPattern = adapterWith({ pattern: { intervalWeeks: 2, daysOfWeek: ['MONDAY'], until: '2030-03-01' } })
    expect(await withPattern.adapter.getSeriesPattern(4)).toEqual({
      intervalWeeks: 2,
      daysOfWeek: ['MONDAY'],
      end: { kind: 'until', until: '2030-03-01' },
    })
    expect(withPattern.http).toHaveBeenCalledWith('/api/bookings/4/series')
    expect(await adapterWith({ pattern: null }).adapter.getSeriesPattern(4)).toBeNull()
  })

  it('create y createRecurring envían color y emoji', async () => {
    const { http, adapter } = adapterWith({ id: 1 })
    await adapter.create({ spaceId: 2, start, end, color: 'sky', emoji: '🎵' })
    expect(http.mock.calls[0][2]).toMatchObject({ color: 'sky', emoji: '🎵' })
    const pattern = { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'count', occurrences: 2 } } as const
    const series = adapterWith([{ id: 1 }, { id: 2 }])
    await series.adapter.createRecurring({ spaceId: 2, start, end, pattern, color: 'teal', emoji: '🙏' })
    expect(series.http.mock.calls[0][2]).toMatchObject({ color: 'teal', emoji: '🙏' })
  })
})

describe('privacidad', () => {
  it('el calendario no deja pasar campos que la API no declara (correo de otras personas)', async () => {
    const { adapter } = adapterWith([
      {
        id: null, spaceId: 1, start: 'a', end: 'b', manageable: false, bookedBy: 'Ana',
        email: 'ana@example.com', reason: undefined,
      },
    ])
    const [entry] = await adapter.listCalendar({ locationId: 1, spaceId: null, from: start, to: end })
    expect(entry).not.toHaveProperty('email')
    expect(entry.bookedBy).toBe('Ana')
    expect(entry.id).toBeNull()
  })

  it('el calendario de otras personas trae motivo, color y emoji, y un color desconocido se descarta', async () => {
    const { adapter } = adapterWith([
      { id: null, spaceId: 1, start: 'a', end: 'b', manageable: false, bookedBy: 'Ana', reason: 'Coro', color: 'emerald', emoji: '🎵' },
      { id: null, spaceId: 1, start: 'c', end: 'd', manageable: false, bookedBy: 'Bea', reason: null, color: 'red;x:y', emoji: null },
    ])
    const [first, second] = await adapter.listCalendar({ locationId: 1, spaceId: null, from: start, to: end })
    expect(first).toMatchObject({ reason: 'Coro', color: 'emerald', emoji: '🎵' })
    expect(second.color).toBeUndefined()
    expect(second.emoji).toBeUndefined()
  })
})
