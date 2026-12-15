import { describe, expect, it, vi } from 'vitest'
import { HttpCatalogAdapter } from './HttpCatalogAdapter'
import { HttpClosureAdapter } from './HttpClosureAdapter'
import { HttpLocationAdapter } from './HttpLocationAdapter'
import { HttpOpeningHoursAdapter } from './HttpOpeningHoursAdapter'
import { HttpSpaceAdapter } from './HttpSpaceAdapter'
import { HttpUserAdapter } from './HttpUserAdapter'
import { HttpBookingAdapter } from './HttpBookingAdapter'

const http = (response: unknown = null) => vi.fn().mockResolvedValue(response)
const fields = { name: 'Templo', description: 'd', address: 'c', timezone: 'Europe/Madrid' }
const locationDto = { id: 1, ...fields, active: true }

describe('HttpLocationAdapter: contrato con la API de administración', () => {
  it('list: GET /api/admin/locations', async () => {
    const h = http([locationDto])
    expect(await new HttpLocationAdapter(h as never).list()).toEqual([locationDto])
    expect(h).toHaveBeenCalledWith('/api/admin/locations')
  })
  it('create: POST con los cuatro campos', async () => {
    const h = http(locationDto)
    await new HttpLocationAdapter(h as never).create(fields)
    expect(h).toHaveBeenCalledWith('/api/admin/locations', 'POST', fields)
  })
  it('update: PUT /api/admin/locations/{id} sin enviar el id en el cuerpo', async () => {
    const h = http(locationDto)
    await new HttpLocationAdapter(h as never).update({ locationId: 7, ...fields })
    expect(h).toHaveBeenCalledWith('/api/admin/locations/7', 'PUT', fields)
  })
  it('setActive: POST /active con { active }', async () => {
    const h = http(locationDto)
    await new HttpLocationAdapter(h as never).setActive(7, false)
    expect(h).toHaveBeenCalledWith('/api/admin/locations/7/active', 'POST', { active: false })
  })
})

describe('HttpOpeningHoursAdapter', () => {
  const slots = [{ day: 'FRIDAY' as const, open: '09:00', close: '12:00' }]
  it('get: GET /hours', async () => {
    const h = http(slots)
    expect(await new HttpOpeningHoursAdapter(h as never).get(3)).toEqual(slots)
    expect(h).toHaveBeenCalledWith('/api/admin/locations/3/hours')
  })
  it('replace: PUT /hours con { slots }', async () => {
    const h = http(slots)
    expect(await new HttpOpeningHoursAdapter(h as never).replace({ locationId: 3, slots })).toEqual(slots)
    expect(h).toHaveBeenCalledWith('/api/admin/locations/3/hours', 'PUT', { slots })
  })
})

describe('HttpClosureAdapter', () => {
  const start = new Date('2026-12-24T00:00:00.000Z')
  const end = new Date('2026-12-26T00:00:00.000Z')
  it('list: GET /closures', async () => {
    const h = http([{ id: 1, start: 'a', end: 'b', reason: 'Navidad' }])
    expect(await new HttpClosureAdapter(h as never).list(3)).toEqual([{ id: 1, start: 'a', end: 'b', reason: 'Navidad' }])
    expect(h).toHaveBeenCalledWith('/api/admin/locations/3/closures')
  })
  it('add: POST con fechas ISO y motivo omitido si está vacío', async () => {
    const h = http({ id: 1, start: 'a', end: 'b' })
    await new HttpClosureAdapter(h as never).add({ locationId: 3, start, end, reason: '' })
    expect(h).toHaveBeenCalledWith('/api/admin/locations/3/closures', 'POST', {
      start: start.toISOString(),
      end: end.toISOString(),
      reason: undefined,
    })
  })
  it('remove: DELETE /closures/{id}', async () => {
    const h = http()
    await new HttpClosureAdapter(h as never).remove({ locationId: 3, closureId: 9 })
    expect(h).toHaveBeenCalledWith('/api/admin/locations/3/closures/9', 'DELETE')
  })
})

describe('HttpSpaceAdapter', () => {
  const fields = { locationId: 1, name: 'Sala', description: '', capacity: 10, minBookingMinutes: 15 }
  const dto = { id: 5, ...fields, active: true }
  it('list: GET /api/admin/spaces', async () => {
    const h = http([dto])
    expect(await new HttpSpaceAdapter(h as never).list()).toEqual([dto])
    expect(h).toHaveBeenCalledWith('/api/admin/spaces')
  })
  it('create: POST', async () => {
    const h = http(dto)
    await new HttpSpaceAdapter(h as never).create(fields)
    expect(h).toHaveBeenCalledWith('/api/admin/spaces', 'POST', fields)
  })
  it('update: PUT /api/admin/spaces/{id} sin el id en el cuerpo', async () => {
    const h = http(dto)
    await new HttpSpaceAdapter(h as never).update({ spaceId: 5, ...fields })
    expect(h).toHaveBeenCalledWith('/api/admin/spaces/5', 'PUT', fields)
  })
  it('setActive: POST /active', async () => {
    const h = http(dto)
    await new HttpSpaceAdapter(h as never).setActive(5, true)
    expect(h).toHaveBeenCalledWith('/api/admin/spaces/5/active', 'POST', { active: true })
  })
})

describe('HttpUserAdapter', () => {
  const dto = { id: 1, email: 'a@b.c', fullName: 'Ana', role: 'USER' as const, status: 'PENDING' as const }
  it('list: con y sin filtro de estado', async () => {
    const h = http([dto])
    const adapter = new HttpUserAdapter(h as never)
    await adapter.list({ status: 'PENDING' })
    await adapter.list({})
    expect(h.mock.calls.map((c) => c[0])).toEqual(['/api/admin/users?status=PENDING', '/api/admin/users'])
  })
  it('changeStatus: POST /status', async () => {
    const h = http(dto)
    await new HttpUserAdapter(h as never).changeStatus({ userId: 4, status: 'ACTIVE' })
    expect(h).toHaveBeenCalledWith('/api/admin/users/4/status', 'POST', { status: 'ACTIVE' })
  })
  it('changeRole: POST /role con { role }', async () => {
    const h = http({ ...dto, role: 'ADMIN' })
    expect((await new HttpUserAdapter(h as never).changeRole({ userId: 4, role: 'ADMIN' })).role).toBe('ADMIN')
    expect(h).toHaveBeenCalledWith('/api/admin/users/4/role', 'POST', { role: 'ADMIN' })
  })
  it('delete: DELETE /api/admin/users/{id}', async () => {
    const h = http(null)
    await new HttpUserAdapter(h as never).delete({ userId: 4 })
    expect(h).toHaveBeenCalledWith('/api/admin/users/4', 'DELETE')
  })
  it('resetPassword: POST /password-reset y devuelve la contraseña temporal', async () => {
    const h = http({ temporaryPassword: 'Temporal-123' })
    expect(await new HttpUserAdapter(h as never).resetPassword({ userId: 4 })).toBe('Temporal-123')
    expect(h).toHaveBeenCalledWith('/api/admin/users/4/password-reset', 'POST')
  })
})

describe('HttpBookingAdapter.listUpcoming', () => {
  it('GET /api/admin/bookings', async () => {
    const dto = { id: 1, userEmail: 'a@b.c', userName: 'Ana', spaceName: 'S', locationName: 'L', start: 'a', end: 'b', reason: 'x' }
    const h = http([dto])
    expect(await new HttpBookingAdapter(h as never).listUpcoming()).toEqual([dto])
    expect(h).toHaveBeenCalledWith('/api/admin/bookings')
  })
})

describe('cierres semanales (HttpClosureAdapter y HttpCatalogAdapter)', () => {
  const dto = { id: 3, days: ['SATURDAY', 'SUNDAY'], start: '13:30', end: '15:30', validFrom: null, validUntil: '2027-12-31', reason: 'Comida' }
  it('listRecurring: GET y mapeo de campos opcionales', async () => {
    const h = http([dto])
    expect(await new HttpClosureAdapter(h as never).listRecurring(2)).toEqual([
      { id: 3, days: ['SATURDAY', 'SUNDAY'], start: '13:30', end: '15:30', validFrom: undefined, validUntil: '2027-12-31', reason: 'Comida' },
    ])
    expect(h).toHaveBeenCalledWith('/api/admin/locations/2/recurring-closures')
  })
  it('addRecurring: POST con días, franja y fechas vacías como ausentes', async () => {
    const h = http(dto)
    await new HttpClosureAdapter(h as never).addRecurring({
      locationId: 2, days: ['SATURDAY', 'SUNDAY'], start: '13:30', end: '15:30', validFrom: '', validUntil: '2027-12-31', reason: '',
    })
    expect(h).toHaveBeenCalledWith('/api/admin/locations/2/recurring-closures', 'POST', {
      days: ['SATURDAY', 'SUNDAY'], start: '13:30', end: '15:30', validFrom: undefined, validUntil: '2027-12-31', reason: undefined,
    })
  })
  it('removeRecurring: DELETE', async () => {
    const h = http(null)
    await new HttpClosureAdapter(h as never).removeRecurring({ locationId: 2, closureId: 3 })
    expect(h).toHaveBeenCalledWith('/api/admin/locations/2/recurring-closures/3', 'DELETE')
  })
  it('catálogo: GET /api/catalog/locations/{id}/recurring-closures', async () => {
    const h = http([{ days: ['SUNDAY'], start: '13:30', end: '15:30' }])
    expect(await new HttpCatalogAdapter(h as never).listRecurringClosures(2)).toEqual([
      { days: ['SUNDAY'], start: '13:30', end: '15:30', validFrom: undefined, validUntil: undefined, reason: undefined },
    ])
    expect(h).toHaveBeenCalledWith('/api/catalog/locations/2/recurring-closures')
  })
})
