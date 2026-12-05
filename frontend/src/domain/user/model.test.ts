import { describe, expect, it } from 'vitest'
import { allowedStatusChanges } from './model'

describe('allowedStatusChanges (transiciones del dominio)', () => {
  it('pendiente: aprobar o rechazar', () => expect(allowedStatusChanges('PENDING')).toEqual(['ACTIVE', 'REJECTED']))
  it('rechazado: solo aprobar', () => expect(allowedStatusChanges('REJECTED')).toEqual(['ACTIVE']))
  it('activo: solo bloquear', () => expect(allowedStatusChanges('ACTIVE')).toEqual(['BLOCKED']))
  it('bloqueado: solo desbloquear', () => expect(allowedStatusChanges('BLOCKED')).toEqual(['ACTIVE']))
})
