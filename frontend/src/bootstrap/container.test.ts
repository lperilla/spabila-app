import { describe, expect, it, vi } from 'vitest'
import { createUseCases } from './container'

describe('composición: casos de uso conectados a sus adaptadores', () => {
  it('cada caso de uso llega a su endpoint', async () => {
    const http = vi.fn().mockResolvedValue(null)
    const useCases = createUseCases(http as never)

    await useCases.cancelBooking.execute(5)
    await useCases.cancelBookingSeries.execute(5)
    await useCases.finishBooking.execute(5)
    await useCases.listMyBookings.execute().catch(() => undefined) // el mock devuelve null: solo importa la ruta
    await useCases.listCatalog.execute().catch(() => undefined)
    await useCases.searchMyBookings
      .execute({ status: 'PAST', spaceId: null, from: null, to: null, recurring: null, text: '', newestFirst: true, page: 1, size: 25 })
      .catch(() => undefined)

    const paths = http.mock.calls.map((c) => c[0])
    expect(paths).toEqual([
      '/api/bookings/5/cancel',
      '/api/bookings/5/cancel-series',
      '/api/bookings/5/finish',
      '/api/bookings/mine',
      '/api/catalog',
      '/api/bookings/mine/search?status=PAST&dir=desc&page=1&size=25',
    ])
  })

  it('modificar una reserva y leer los cierres llegan a su endpoint', async () => {
    const empty = { items: [], hasConflicts: false, hasBlockingConflicts: false }
    const http = vi.fn().mockImplementation(async (path: string) => (path.includes('/preview') ? empty : []))
    const uc = createUseCases(http as never)
    const when = new Date('2026-12-24T10:00:00Z')

    await uc.updateBooking.execute({ bookingId: 6, spaceId: 2, start: when, end: when })
    await uc.listMyBookingSpaces.execute({ status: 'ALL', from: null, to: null, recurring: null, text: '' })
    await uc.previewRecurringBooking.execute({
      spaceId: 2,
      start: when,
      end: when,
      pattern: { intervalWeeks: 1, daysOfWeek: [], end: { kind: 'count', occurrences: 2 } },
    })
    await uc.previewBookingSeriesUpdate.execute({ bookingId: 6, spaceId: 2, start: when, end: when, scope: 'ENTIRE_SERIES' })
    await uc.getBookingSeriesPattern.execute(6)
    await uc.updateBookingSeries.execute({ bookingId: 6, spaceId: 2, start: when, end: when, scope: 'ENTIRE_SERIES' })
    await uc.listCatalogClosures.execute(2)

    expect(http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}`)).toEqual([
      'PUT /api/bookings/6',
      'GET /api/bookings/mine/spaces?status=ALL',
      'POST /api/bookings/recurring/preview',
      'POST /api/bookings/6/series/preview',
      'GET /api/bookings/6/series',
      'PUT /api/bookings/6/series',
      'GET /api/catalog/locations/2/closures',
    ])
  })

  it('los casos de uso del perfil llegan a su endpoint', async () => {
    const http = vi.fn().mockResolvedValue({ id: 1, email: 'a@b.c', fullName: 'Ana', role: 'USER', hasPhoto: false })
    const uc = createUseCases(http as never)

    await uc.getMyProfile.execute()
    await uc.updateProfile.execute({ fullName: 'Ana' })
    await uc.changePassword.execute({ currentPassword: 'a', newPassword: 'b' })
    await uc.setProfilePhoto.execute({ photo: new Blob(['x']) })
    await uc.removeProfilePhoto.execute()

    expect(http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}`)).toEqual([
      'GET /api/profile',
      'PUT /api/profile',
      'PUT /api/profile/password',
      'PUT /api/profile/photo',
      'DELETE /api/profile/photo',
    ])
  })

  it('los casos de uso del sitio llegan a su endpoint', async () => {
    const http = vi.fn().mockResolvedValue({ name: 'Acme', hasLogo: false })
    const uc = createUseCases(http as never)

    await uc.getSiteInfo.execute()
    await uc.updateSiteName.execute({ name: 'Acme' })
    await uc.setSiteLogo.execute({ logo: new Blob(['x']) })
    await uc.removeSiteLogo.execute()

    expect(http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}`)).toEqual([
      'GET /api/site',
      'PUT /api/admin/site',
      'PUT /api/admin/site/logo',
      'DELETE /api/admin/site/logo',
    ])
  })

  it('los casos de uso de administración llegan a su endpoint', async () => {
    // Sirve para listas y para páginas (`items`).
    const http = vi.fn().mockResolvedValue(Object.assign([], { items: [], page: 0, size: 10, total: 0 }))
    const uc = createUseCases(http as never)
    const start = new Date('2026-12-24T00:00:00Z')

    await uc.listLocations.execute()
    await uc.listSpaces.execute()
    await uc.listUsers.execute({ status: 'PENDING' })
    await uc.listUpcomingBookings.execute()
    await uc.searchBookings.execute({ status: 'UPCOMING', spaceId: null, from: null, to: null, recurring: null, text: '', newestFirst: false, page: 0, size: 10 })
    await uc.getOpeningHours.execute(2)
    await uc.listClosures.execute(2)
    await uc.activateSpace.execute(5)
    await uc.deactivateSpace.execute(5)
    await uc.activateLocation.execute(2)
    await uc.deactivateLocation.execute(2)
    await uc.changeUserStatus.execute({ userId: 4, status: 'ACTIVE' })
    await uc.resetUserPassword.execute({ userId: 4 })
    await uc.deleteUser.execute({ userId: 4 })
    await uc.removeClosure.execute({ locationId: 2, closureId: 8 })
    await uc.addClosure.execute({ locationId: 2, start, end: start })

    const calls = http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}${c[2] && 'active' in c[2] ? ' ' + c[2].active : ''}`)
    expect(calls).toEqual([
      'GET /api/admin/locations',
      'GET /api/admin/spaces',
      'GET /api/admin/users?status=PENDING',
      'GET /api/admin/bookings',
      'GET /api/admin/bookings/search?status=UPCOMING&dir=asc&page=0&size=10',
      'GET /api/admin/locations/2/hours',
      'GET /api/admin/locations/2/closures',
      'POST /api/admin/spaces/5/active true',
      'POST /api/admin/spaces/5/active false',
      'POST /api/admin/locations/2/active true',
      'POST /api/admin/locations/2/active false',
      'POST /api/admin/users/4/status',
      'POST /api/admin/users/4/password-reset',
      'DELETE /api/admin/users/4',
      'DELETE /api/admin/locations/2/closures/8',
      'POST /api/admin/locations/2/closures',
    ])
  })

  it('los casos de uso de sesión llegan a su endpoint', async () => {
    const http = vi.fn().mockResolvedValue({ id: 1, email: 'a', fullName: 'A', role: 'USER', status: 'PENDING' })
    const uc = createUseCases(http as never)
    await uc.getCaptchaConfig.execute()
    await uc.getCurrentUser.execute()
    await uc.authenticateUser.execute({ email: 'a', password: 'p' })
    await uc.registerUser.execute({ email: 'a', fullName: 'A', password: 'p' })
    await uc.logoutUser.execute()
    expect(http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}`)).toEqual([
      'GET /api/auth/captcha',
      'GET /api/auth/me',
      'POST /api/auth/login',
      'POST /api/auth/register',
      'POST /api/auth/logout',
    ])
  })

  it('los errores del adaptador llegan intactos a quien llama', async () => {
    const boom = new Error('fallo')
    const useCases = createUseCases(vi.fn().mockRejectedValue(boom) as never)
    await expect(useCases.cancelBooking.execute(1)).rejects.toBe(boom)
  })

  it('seguridad y roles llegan a su endpoint', async () => {
    const http = vi.fn().mockResolvedValue({ items: [], page: 0, size: 25, total: 0, deleted: 0, id: 1, email: 'a', fullName: 'A', role: 'ADMIN', status: 'ACTIVE' })
    const uc = createUseCases(http as never)
    const none = { text: '', lock: 'ALL' as const, minFailures: null, from: null, to: null }

    await uc.searchLoginAttempts.execute({ ...none, sort: 'EMAIL', descending: false, page: 0, size: 25 })
    await uc.deleteLoginAttempts.execute({ ...none, email: 'a@b.es' })
    await uc.changeUserRole.execute({ userId: 4, role: 'ADMIN' })

    expect(http.mock.calls.map((c) => `${c[1] ?? 'GET'} ${c[0]}`)).toEqual([
      'GET /api/admin/security/login-attempts?sort=EMAIL&dir=asc&page=0&size=25',
      'DELETE /api/admin/security/login-attempts?email=a%40b.es',
      'POST /api/admin/users/4/role',
    ])
  })
})
