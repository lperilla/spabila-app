import { describe, expect, it } from 'vitest'
import { URL_BASE, signIn } from './support'
import { createUseCases } from '@/bootstrap/container'
import { endOptions, startOptions } from '@/domain/booking/availability'
import { DomainError } from '@/domain/shared/errors'
import { addDays, zonedInstant, zonedParts } from '@/domain/shared/time'

/**
 * Regresión de extremo a extremo de las reservas: los casos de uso reales contra la API real.
 * Necesita backend y PostgreSQL en marcha:
 *   SPABILA_E2E_URL=http://localhost:8080 SPABILA_E2E_EMAIL=… SPABILA_E2E_PASSWORD=… npm run test:e2e
 * Crea reservas en una fecha lejana y las cancela al terminar.
 */
describe.skipIf(!URL_BASE)('reservas contra la API real', () => {
  it('crear, consultar, detectar conflicto, cancelar y series', async () => {
    const uc = createUseCases()
    await signIn(() => uc.listCatalog.execute())

    const locations = await uc.listCatalog.execute()
    const location = locations.find((l) => l.spaces.length > 0)!
    const space = location.spaces[0]
    expect(location, 'hace falta un lugar con salas').toBeDefined()

    // Primer día abierto a partir de dentro de ~200 días (lejos de los datos reales).
    const now = new Date()
    let date = addDays(zonedParts(now, location.timezone).date, 200)
    while (startOptions(location, space, date, '0000-00-00', now).length === 0) date = addDays(date, 1)
    const start = startOptions(location, space, date, '0000-00-00', now)[0]
    const end = endOptions(location, space, date, start)[0]
    const from = zonedInstant(date, start, location.timezone)
    const to = zonedInstant(date, end, location.timezone)
    const dayFrom = zonedInstant(date, '00:00', location.timezone)
    const dayTo = zonedInstant(addDays(date, 1), '00:00', location.timezone)
    const created: number[] = []

    try {
      // Crear
      const booking = await uc.createBooking.execute({ spaceId: space.id, start: from, end: to, reason: 'e2e regresión' })
      created.push(booking.id)
      expect(booking.id).toBeGreaterThan(0)

      // Aparece en mis reservas, en el calendario y en la agenda
      expect((await uc.listMyBookings.execute()).some((b) => b.id === booking.id)).toBe(true)
      const entries = await uc.listCalendar.execute({ locationId: location.id, spaceId: null, from: dayFrom, to: dayTo })
      const mine = entries.find((e) => e.id === booking.id)
      expect(mine?.manageable).toBe(true)
      expect(mine?.spaceId).toBe(space.id)
      const agenda = await uc.listAgenda.execute({ spaceId: space.id, from: dayFrom, to: dayTo })
      expect(agenda.some((s) => new Date(s.start).getTime() === from.getTime())).toBe(true)

      // Conflicto: mismo hueco → error de dominio con code
      const conflict = await uc.createBooking
        .execute({ spaceId: space.id, start: from, end: to })
        .catch((e) => e as DomainError)
      expect(conflict).toBeInstanceOf(DomainError)
      expect((conflict as DomainError).code).toBe('SLOT_UNAVAILABLE')

      // Cancelar
      await uc.cancelBooking.execute(booking.id)
      created.pop()
      expect((await uc.listMyBookings.execute()).some((b) => b.id === booking.id)).toBe(false)

      // La búsqueda paginada ya no la ofrece como próxima, pero sí como cancelada (filtrando por sala y fechas)
      const query = { spaceId: space.id, from: dayFrom, to: dayTo, recurring: null, text: 'e2e', newestFirst: false, page: 0, size: 10 }
      expect((await uc.searchMyBookings.execute({ ...query, status: 'UPCOMING' })).items.some((b) => b.id === booking.id)).toBe(false)
      const cancelled = await uc.searchMyBookings.execute({ ...query, status: 'CANCELLED' })
      expect(cancelled.items.find((b) => b.id === booking.id)?.status).toBe('CANCELLED')

      // Serie semanal de siempre (2 reservas): se crean y se cancelan juntas
      const weekly = { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'count', occurrences: 2 } } as const
      const series = await uc.createRecurringBooking.execute({ spaceId: space.id, start: from, end: to, pattern: weekly })
      created.push(...series.map((s) => s.id))
      expect(series).toHaveLength(2)
      const listed = (await uc.listMyBookings.execute()).filter((b) => series.some((s) => s.id === b.id))
      expect(listed).toHaveLength(2)
      expect(listed.every((b) => b.recurring)).toBe(true)
      await uc.cancelBookingSeries.execute(series[0].id)
      created.length = 0
      expect((await uc.listMyBookings.execute()).some((b) => series.some((s) => s.id === b.id))).toBe(false)

      // Estilo Outlook: cada 2 semanas
      const everyOther = { intervalWeeks: 2, daysOfWeek: [], end: { kind: 'count', occurrences: 2 } } as const
      const biweekly = await uc.createRecurringBooking.execute({ spaceId: space.id, start: from, end: to, pattern: everyOther })
      created.push(...biweekly.map((s) => s.id))
      const starts = (await uc.listMyBookings.execute()).filter((b) => biweekly.some((s) => s.id === b.id)).map((b) => b.start).sort()
      expect(starts).toHaveLength(2)
      expect((new Date(starts[1]).getTime() - new Date(starts[0]).getTime()) / 86_400_000).toBeCloseTo(14, 0)
      await uc.cancelBookingSeries.execute(biweekly[0].id)
      created.length = 0

      // Estilo Outlook: hasta una fecha (el mismo día de la semana, una semana después)
      const untilPattern = { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'until', until: addDays(date, 7) } } as const
      const untilSeries = await uc.createRecurringBooking.execute({ spaceId: space.id, start: from, end: to, pattern: untilPattern })
      created.push(...untilSeries.map((s) => s.id))
      expect(untilSeries).toHaveLength(2)
      await uc.cancelBookingSeries.execute(untilSeries[0].id)
      created.length = 0

      // Una serie inválida (fecha final anterior) la rechaza el servidor con INVALID_RECURRENCE
      const bad = await uc.createRecurringBooking
        .execute({ spaceId: space.id, start: from, end: to, pattern: { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'until', until: addDays(date, -1) } } })
        .catch((e) => e as DomainError)
      expect((bad as DomainError).code).toBe('INVALID_RECURRENCE')
    } finally {
      for (const id of created) await uc.cancelBooking.execute(id).catch(() => undefined)
    }
  })
})
