import { describe, expect, it, vi } from 'vitest'
import { HttpLoginAttemptAdapter } from './HttpLoginAttemptAdapter'

const BASE = '/api/admin/security/login-attempts'
const dto = { email: 'ana@correo.es', failures: 5, lastFailureAt: '2026-12-15T10:00:00Z', lockedUntil: '2026-12-15T10:15:00Z', locked: true }
const query = {
  text: '',
  lock: 'ALL' as const,
  minFailures: null,
  from: null,
  to: null,
  sort: 'LAST_FAILURE' as const,
  descending: true,
  page: 0,
  size: 25,
}

describe('HttpLoginAttemptAdapter: contrato con la API de seguridad', () => {
  it('search: sin filtros solo envía orden y página, y mapea las fechas', async () => {
    const h = vi.fn().mockResolvedValue({ items: [dto, { ...dto, lockedUntil: null, locked: false }], page: 0, size: 25, total: 2 })

    const page = await new HttpLoginAttemptAdapter(h as never).search(query)

    expect(h).toHaveBeenCalledWith(`${BASE}?sort=LAST_FAILURE&dir=desc&page=0&size=25`)
    expect(page.total).toBe(2)
    expect(page.items[0].lastFailureAt).toEqual(new Date('2026-12-15T10:00:00Z'))
    expect(page.items[0].lockedUntil).toEqual(new Date('2026-12-15T10:15:00Z'))
    expect(page.items[1].lockedUntil).toBeNull()
  })

  it('search: envía cada filtro con el nombre de la API', async () => {
    const h = vi.fn().mockResolvedValue({ items: [], page: 1, size: 10, total: 0 })

    await new HttpLoginAttemptAdapter(h as never).search({
      ...query,
      text: 'ana',
      lock: 'LOCKED',
      minFailures: 3,
      from: new Date('2026-12-15T00:00:00Z'),
      to: new Date('2026-12-16T00:00:00Z'),
      sort: 'FAILURES',
      descending: false,
      page: 1,
      size: 10,
    })

    const params = new URL(h.mock.calls[0][0], 'http://x').searchParams
    expect(Object.fromEntries(params)).toEqual({
      q: 'ana',
      lock: 'LOCKED',
      minFailures: '3',
      from: '2026-12-15T00:00:00.000Z',
      to: '2026-12-16T00:00:00.000Z',
      sort: 'FAILURES',
      dir: 'asc',
      page: '1',
      size: '10',
    })
  })

  it('delete: DELETE con los filtros (sin página) y devuelve cuántos se borraron', async () => {
    const h = vi.fn().mockResolvedValue({ deleted: 4 })

    const deleted = await new HttpLoginAttemptAdapter(h as never).delete({
      text: 'ana',
      lock: 'LOCKED',
      minFailures: null,
      from: null,
      to: null,
    })

    expect(deleted).toBe(4)
    expect(h).toHaveBeenCalledWith(`${BASE}?q=ana&lock=LOCKED`, 'DELETE')
  })

  it('delete de un correo concreto y de todo (sin filtros)', async () => {
    const h = vi.fn().mockResolvedValue({ deleted: 1 })
    const adapter = new HttpLoginAttemptAdapter(h as never)
    const none = { text: '', lock: 'ALL' as const, minFailures: null, from: null, to: null }

    await adapter.delete({ ...none, email: 'ana@correo.es' })
    await adapter.delete(none)

    expect(h.mock.calls).toEqual([[`${BASE}?email=ana%40correo.es`, 'DELETE'], [BASE, 'DELETE']])
  })
})
