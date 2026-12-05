import { describe, expect, it, vi } from 'vitest'
import { HttpSiteAdapter } from './HttpSiteAdapter'

describe('HttpSiteAdapter: contrato con /api/site', () => {
  it('get: GET /api/site y mapea nombre y dirección del logo con su versión', async () => {
    const h = vi.fn().mockResolvedValue({ name: 'Acme', hasLogo: true, logoVersion: 99, extra: 'no debe pasar' })
    const site = await new HttpSiteAdapter(h as never).get()
    expect(h).toHaveBeenCalledWith('/api/site')
    expect(site).toEqual({ name: 'Acme', logoUrl: '/api/site/logo?v=99' })
  })

  it('sin nombre ni logo no hay nada que mostrar', async () => {
    const h = vi.fn().mockResolvedValue({ name: null, hasLogo: false, logoVersion: null })
    expect(await new HttpSiteAdapter(h as never).get()).toEqual({ name: undefined, logoUrl: undefined })
  })

  it('updateName: PUT /api/admin/site con el nombre', async () => {
    const h = vi.fn().mockResolvedValue({ name: 'Acme', hasLogo: false })
    const site = await new HttpSiteAdapter(h as never).updateName({ name: 'Acme' })
    expect(h).toHaveBeenCalledWith('/api/admin/site', 'PUT', { name: 'Acme' })
    expect(site.name).toBe('Acme')
  })

  it('setLogo: PUT multipart con el campo «file»', async () => {
    const h = vi.fn().mockResolvedValue({ hasLogo: true, logoVersion: 1 })
    const site = await new HttpSiteAdapter(h as never).setLogo({ logo: new Blob(['x'], { type: 'image/png' }) })
    const [url, method, body] = h.mock.calls[0]
    expect([url, method]).toEqual(['/api/admin/site/logo', 'PUT'])
    expect(body).toBeInstanceOf(FormData)
    expect((body as FormData).get('file')).toBeInstanceOf(Blob)
    expect(site.logoUrl).toBe('/api/site/logo?v=1')
  })

  it('removeLogo: DELETE /api/admin/site/logo', async () => {
    const h = vi.fn().mockResolvedValue({ name: 'Acme', hasLogo: false })
    const site = await new HttpSiteAdapter(h as never).removeLogo()
    expect(h).toHaveBeenCalledWith('/api/admin/site/logo', 'DELETE')
    expect(site.logoUrl).toBeUndefined()
  })
})
