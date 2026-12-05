import { describe, expect, it, vi } from 'vitest'
import { HttpSessionAdapter } from './HttpSessionAdapter'
import { HttpUserAdapter } from './HttpUserAdapter'

const dto = { id: 1, email: 'a@b.c', fullName: 'Ana', role: 'USER' as const }

describe('HttpSessionAdapter: contrato con /api/auth', () => {
  it('current: GET /api/auth/me', async () => {
    const h = vi.fn().mockResolvedValue(dto)
    expect(await new HttpSessionAdapter(h as never).current()).toEqual(dto)
    expect(h).toHaveBeenCalledWith('/api/auth/me')
  })
  it('current: construye la dirección de la foto con su versión', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, hasPhoto: true, photoVersion: 99 })
    expect((await new HttpSessionAdapter(h as never).current()).photoUrl).toBe('/api/users/1/photo?v=99')
  })
  it('login: POST con correo y contraseña', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, passwordHash: 'no debe pasar' })
    const me = await new HttpSessionAdapter(h as never).login({ email: 'a@b.c', password: 'secreta123' })
    expect(h).toHaveBeenCalledWith('/api/auth/login', 'POST', { email: 'a@b.c', password: 'secreta123' })
    expect(me).toEqual(dto) // mapeo campo a campo: no se cuela nada más
  })
  it('logout: POST /api/auth/logout', async () => {
    const h = vi.fn().mockResolvedValue(null)
    await new HttpSessionAdapter(h as never).logout()
    expect(h).toHaveBeenCalledWith('/api/auth/logout', 'POST')
  })
})

describe('HttpUserAdapter.register', () => {
  it('POST /api/auth/register y devuelve el estado de la cuenta', async () => {
    const h = vi.fn().mockResolvedValue({ status: 'PENDING' })
    const result = await new HttpUserAdapter(h as never).register({ email: 'a@b.c', fullName: 'Ana', password: 'secreta123' })
    expect(h).toHaveBeenCalledWith('/api/auth/register', 'POST', { email: 'a@b.c', fullName: 'Ana', password: 'secreta123' })
    expect(result).toEqual({ status: 'PENDING' })
  })
})
