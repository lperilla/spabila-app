import { describe, expect, it } from 'vitest'
import { createUseCases } from '@/bootstrap/container'
import { URL_BASE, signIn } from './support'

/**
 * Regresión de extremo a extremo de la administración contra la API real.
 * Solo hace operaciones reversibles: no crea lugares ni salas, repone el horario tal cual y elimina el cierre que añade.
 */
describe.skipIf(!URL_BASE)('administración contra la API real', () => {
  it('lista lugares, salas, usuarios y reservas; horario idempotente; cierre añadido y eliminado', async () => {
    const uc = createUseCases()
    await signIn(() => uc.listCatalog.execute())

    const locations = await uc.listLocations.execute()
    const spaces = await uc.listSpaces.execute()
    expect(locations.length).toBeGreaterThan(0)
    expect(spaces.every((s) => locations.some((l) => l.id === s.locationId))).toBe(true)

    const users = await uc.listUsers.execute({})
    expect(users.some((u) => u.role === 'ADMIN')).toBe(true)
    const pending = await uc.listUsers.execute({ status: 'PENDING' })
    expect(pending.every((u) => u.status === 'PENDING')).toBe(true)

    const upcoming = await uc.listUpcomingBookings.execute()
    expect(Array.isArray(upcoming)).toBe(true)

    // Horario: guardar lo mismo que hay no cambia nada
    const location = locations[0]
    const hours = await uc.getOpeningHours.execute(location.id)
    const saved = await uc.replaceOpeningHours.execute({ locationId: location.id, slots: hours })
    expect(saved).toEqual(hours)

    // Cierre: añadir y eliminar (fecha lejana)
    const start = new Date('2031-01-01T00:00:00Z')
    const end = new Date('2031-01-02T00:00:00Z')
    const before = await uc.listClosures.execute(location.id)
    const closure = await uc.addClosure.execute({ locationId: location.id, start, end, reason: 'e2e regresión' })
    try {
      expect((await uc.listClosures.execute(location.id)).some((c) => c.id === closure.id)).toBe(true)
    } finally {
      await uc.removeClosure.execute({ locationId: location.id, closureId: closure.id })
    }
    expect(await uc.listClosures.execute(location.id)).toEqual(before)
  })
})
