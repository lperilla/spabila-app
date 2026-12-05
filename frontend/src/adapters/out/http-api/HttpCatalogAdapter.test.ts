import { describe, expect, it, vi } from 'vitest'
import { HttpCatalogAdapter } from './HttpCatalogAdapter'

describe('HttpCatalogAdapter', () => {
  it('GET /api/catalog y mapea lugares, horarios y salas', async () => {
    const dto = [
      {
        id: 1, name: 'Templo nuevo', address: 'Calle 1', timezone: 'Europe/Madrid',
        openingHours: [{ day: 'FRIDAY', open: '09:00', close: '12:00' }],
        spaces: [{ id: 5, name: 'Sala 1', capacity: 10, minBookingMinutes: 30 }],
      },
    ]
    const http = vi.fn().mockResolvedValue(dto)
    const [location] = await new HttpCatalogAdapter(http as never).listCatalog()
    expect(http).toHaveBeenCalledWith('/api/catalog')
    expect(location.name).toBe('Templo nuevo')
    expect(location.openingHours).toEqual([{ day: 'FRIDAY', open: '09:00', close: '12:00' }])
    expect(location.spaces[0]).toMatchObject({ id: 5, minBookingMinutes: 30 })
  })
  it('listClosures: GET /api/catalog/locations/{id}/closures y mapea tramo y motivo', async () => {
    const http = vi.fn().mockResolvedValue([
      { start: '2026-12-25T00:00:00Z', end: '2026-12-26T00:00:00Z', reason: 'Navidad' },
      { start: '2027-01-01T00:00:00Z', end: '2027-01-02T00:00:00Z', reason: null },
    ])
    const closures = await new HttpCatalogAdapter(http as never).listClosures(4)
    expect(http).toHaveBeenCalledWith('/api/catalog/locations/4/closures')
    expect(closures).toEqual([
      { start: '2026-12-25T00:00:00Z', end: '2026-12-26T00:00:00Z', reason: 'Navidad' },
      { start: '2027-01-01T00:00:00Z', end: '2027-01-02T00:00:00Z', reason: undefined },
    ])
  })
})
