import { afterEach, describe, expect, it, vi } from 'vitest'
import { DomainError } from '@/domain/shared/errors'
import { httpRequest } from './HttpClient'

function stubBrowser(cookie: string, response: { ok: boolean; body: string }) {
  const fetchMock = vi.fn().mockResolvedValue({ ok: response.ok, text: () => Promise.resolve(response.body) })
  vi.stubGlobal('fetch', fetchMock)
  vi.stubGlobal('document', { cookie })
  return fetchMock
}

afterEach(() => vi.unstubAllGlobals())

describe('httpRequest', () => {
  it('GET: no envía CSRF ni cuerpo y devuelve el JSON', async () => {
    const fetchMock = stubBrowser('XSRF-TOKEN=abc', { ok: true, body: '[{"id":1}]' })
    expect(await httpRequest('/api/bookings/mine')).toEqual([{ id: 1 }])
    expect(fetchMock).toHaveBeenCalledWith('/api/bookings/mine', {
      method: 'GET',
      headers: { 'Content-Type': 'application/json' },
      body: undefined,
    })
  })

  it('POST: añade la cabecera X-XSRF-TOKEN decodificada y el cuerpo JSON', async () => {
    const fetchMock = stubBrowser('x=1; XSRF-TOKEN=a%2Bb', { ok: true, body: '' })
    expect(await httpRequest('/api/bookings/5/cancel', 'POST', { a: 1 })).toBeNull()
    expect(fetchMock).toHaveBeenCalledWith('/api/bookings/5/cancel', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': 'a+b' },
      body: '{"a":1}',
    })
  })

  it('FormData: se envía tal cual y sin Content-Type (lo pone el navegador con su boundary)', async () => {
    const fetchMock = stubBrowser('XSRF-TOKEN=abc', { ok: true, body: '{}' })
    const form = new FormData()
    form.append('file', new Blob(['x']), 'foto')
    await httpRequest('/api/profile/photo', 'PUT', form)
    expect(fetchMock).toHaveBeenCalledWith('/api/profile/photo', {
      method: 'PUT',
      headers: { 'X-XSRF-TOKEN': 'abc' },
      body: form,
    })
  })

  it('traduce el ProblemDetail a un DomainError con code y reservas afectadas', async () => {
    stubBrowser('', {
      ok: false,
      body: JSON.stringify({ detail: 'Horario ocupado', code: 'SLOT_UNAVAILABLE', bookingIds: [3, 4] }),
    })
    const error = (await httpRequest('/api/bookings', 'POST', {}).catch((e) => e)) as DomainError
    expect(error).toBeInstanceOf(DomainError)
    expect(error.message).toBe('Horario ocupado')
    expect(error.code).toBe('SLOT_UNAVAILABLE')
    expect(error.bookingIds).toEqual([3, 4])
  })

  it('un error sin detalle da un mensaje genérico', async () => {
    stubBrowser('', { ok: false, body: '' })
    await expect(httpRequest('/api/x')).rejects.toThrow('Error inesperado')
  })
})
