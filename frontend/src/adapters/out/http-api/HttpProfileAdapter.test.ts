import { describe, expect, it, vi } from 'vitest'
import { HttpProfileAdapter } from './HttpProfileAdapter'

const dto = {
  id: 7,
  email: 'a@b.c',
  fullName: 'Ana',
  phone: '600',
  jobTitle: null,
  role: 'USER' as const,
  hasPhoto: true,
  photoVersion: 123,
}

describe('HttpProfileAdapter: contrato con /api/profile', () => {
  it('get: GET /api/profile y mapea campo a campo (sin cargo ni nada de más)', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, passwordHash: 'no debe pasar' })
    const profile = await new HttpProfileAdapter(h as never).get()
    expect(h).toHaveBeenCalledWith('/api/profile')
    expect(profile).toEqual({
      id: 7,
      email: 'a@b.c',
      fullName: 'Ana',
      phone: '600',
      jobTitle: undefined,
      role: 'USER',
      photoUrl: '/api/users/7/photo?v=123',
    })
  })

  it('sin foto no hay dirección', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, hasPhoto: false, photoVersion: null })
    expect((await new HttpProfileAdapter(h as never).get()).photoUrl).toBeUndefined()
  })

  it('update: PUT con nombre, teléfono y cargo', async () => {
    const h = vi.fn().mockResolvedValue(dto)
    await new HttpProfileAdapter(h as never).update({ fullName: 'Ana', phone: '600', jobTitle: 'Jefa' })
    expect(h).toHaveBeenCalledWith('/api/profile', 'PUT', { fullName: 'Ana', phone: '600', jobTitle: 'Jefa' })
  })

  it('changePassword: PUT /api/profile/password', async () => {
    const h = vi.fn().mockResolvedValue(null)
    await new HttpProfileAdapter(h as never).changePassword({ currentPassword: 'a', newPassword: 'b' })
    expect(h).toHaveBeenCalledWith('/api/profile/password', 'PUT', { currentPassword: 'a', newPassword: 'b' })
  })

  it('setPhoto: PUT multipart con el campo «file»', async () => {
    const h = vi.fn().mockResolvedValue(dto)
    await new HttpProfileAdapter(h as never).setPhoto({ photo: new Blob(['x'], { type: 'image/jpeg' }) })
    const [path, method, body] = h.mock.calls[0]
    expect([path, method]).toEqual(['/api/profile/photo', 'PUT'])
    expect(body).toBeInstanceOf(FormData)
    expect((body as FormData).get('file')).toBeInstanceOf(Blob)
  })

  it('removePhoto: DELETE /api/profile/photo', async () => {
    const h = vi.fn().mockResolvedValue({ ...dto, hasPhoto: false })
    await new HttpProfileAdapter(h as never).removePhoto()
    expect(h).toHaveBeenCalledWith('/api/profile/photo', 'DELETE')
  })
})
