import { describe, expect, it } from 'vitest'
import { allowedStatusChanges, canManage, isAdmin, isSuperAdmin } from './model'

describe('allowedStatusChanges (transiciones del dominio)', () => {
  it('pendiente: aprobar o rechazar', () => expect(allowedStatusChanges('PENDING')).toEqual(['ACTIVE', 'REJECTED']))
  it('rechazado: solo aprobar', () => expect(allowedStatusChanges('REJECTED')).toEqual(['ACTIVE']))
  it('activo: solo bloquear', () => expect(allowedStatusChanges('ACTIVE')).toEqual(['BLOCKED']))
  it('bloqueado: solo desbloquear', () => expect(allowedStatusChanges('BLOCKED')).toEqual(['ACTIVE']))
})

describe('roles', () => {
  it('gestor y superadministrador administran; el usuario no', () => {
    expect(isAdmin('SUPER_ADMIN')).toBe(true)
    expect(isAdmin('ADMIN')).toBe(true)
    expect(isAdmin('USER')).toBe(false)
    expect(isSuperAdmin('SUPER_ADMIN')).toBe(true)
    expect(isSuperAdmin('ADMIN')).toBe(false)
  })
  it('a quién puede gestionar cada rol (igual que el servidor)', () => {
    expect(canManage('SUPER_ADMIN', 'ADMIN')).toBe(true)
    expect(canManage('SUPER_ADMIN', 'USER')).toBe(true)
    expect(canManage('SUPER_ADMIN', 'SUPER_ADMIN')).toBe(false)
    expect(canManage('ADMIN', 'USER')).toBe(true)
    expect(canManage('ADMIN', 'ADMIN')).toBe(false)
    expect(canManage('ADMIN', 'SUPER_ADMIN')).toBe(false)
    expect(canManage('USER', 'USER')).toBe(false)
  })
})
