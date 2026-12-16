import { describe, expect, it, vi } from 'vitest'
import { HttpSessionAdapter } from './HttpSessionAdapter'
import { HttpUserAdapter } from './HttpUserAdapter'

const dto = { id: 1, email: 'a@b.c', fullName: 'Ana', role: 'USER' as const }
const mapped = { ...dto, mustChangePassword: false }

describe('HttpSessionAdapter: contrato con /api/auth', () => {
  it('current: GET /api/auth/me', async () => {
    const h = vi.fn().mockResolvedValue(dto)
    expect(await new HttpSessionAdapter(h as never).current()).toEqual(mapped)
    expect(h).toHaveBeenCalledWith('/api/auth/me')
  })
  it('current: construye la dirección de la foto con su versión', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, hasPhoto: true, photoVersion: 99 })
    expect((await new HttpSessionAdapter(h as never).current()).photoUrl).toBe('/api/users/1/photo?v=99')
  })
  it('current: indica que la contraseña es temporal y debe cambiarse', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, mustChangePassword: true })
    expect((await new HttpSessionAdapter(h as never).current()).mustChangePassword).toBe(true)
  })
  it('login: POST con correo y contraseña', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, passwordHash: 'no debe pasar' })
    const me = await new HttpSessionAdapter(h as never).login({ email: 'a@b.c', password: 'secreta123' })
    expect(h).toHaveBeenCalledWith('/api/auth/login', 'POST', { email: 'a@b.c', password: 'secreta123' })
    expect(me).toEqual(mapped) // mapeo campo a campo: no se cuela nada más
  })
  it('captchaConfig: GET /api/auth/captcha y solo expone la clave pública', async () => {
    const h = vi.fn().mockResolvedValue({ enabled: true, siteKey: '0xAAA', secret: 'no debe pasar' })
    expect(await new HttpSessionAdapter(h as never).captchaConfig()).toEqual({ siteKey: '0xAAA' })
    expect(h).toHaveBeenCalledWith('/api/auth/captcha')
  })
  it('captchaConfig: sin captcha la clave es nula', async () => {
    const h = vi.fn().mockResolvedValue({ enabled: false })
    expect(await new HttpSessionAdapter(h as never).captchaConfig()).toEqual({ siteKey: null })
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

describe('HttpUserAdapter.register con captcha', () => {
  it('envía el token del captcha cuando lo hay', async () => {
    const h = vi.fn().mockResolvedValue({ status: 'PENDING' })
    await new HttpUserAdapter(h as never).register({ email: 'a@b.c', fullName: 'Ana', password: 'secreta123', captchaToken: 'tok' })
    expect(h).toHaveBeenCalledWith('/api/auth/register', 'POST', {
      email: 'a@b.c',
      fullName: 'Ana',
      password: 'secreta123',
      captchaToken: 'tok',
    })
  })
})
