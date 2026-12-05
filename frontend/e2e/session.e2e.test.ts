import { describe, expect, it } from 'vitest'
import { createUseCases } from '@/bootstrap/container'
import { DomainError } from '@/domain/shared/errors'
import { URL_BASE, installBrowserLikeFetch } from './support'

/** Sesión contra la API real: sin sesión se rechaza, al entrar se obtiene el usuario y al salir se pierde. No registra cuentas. */
describe.skipIf(!URL_BASE)('sesión contra la API real', () => {
  it('sin sesión, entrar, usuario actual y salir', async () => {
    installBrowserLikeFetch(URL_BASE!)
    const uc = createUseCases()

    await expect(uc.getCurrentUser.execute()).rejects.toBeInstanceOf(DomainError)

    const bad = await uc.authenticateUser
      .execute({ email: process.env.SPABILA_E2E_EMAIL ?? '', password: 'contraseña-incorrecta' })
      .catch((e) => e as DomainError)
    expect(bad).toBeInstanceOf(DomainError)

    const me = await uc.authenticateUser.execute({
      email: process.env.SPABILA_E2E_EMAIL ?? '',
      password: process.env.SPABILA_E2E_PASSWORD ?? '',
    })
    expect(me.role).toBe('ADMIN')
    expect(await uc.getCurrentUser.execute()).toEqual(me)

    await uc.logoutUser.execute()
    await expect(uc.getCurrentUser.execute()).rejects.toBeInstanceOf(DomainError)
  })
})
