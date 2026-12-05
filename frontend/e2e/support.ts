import { createUseCases } from '@/bootstrap/container'

/** Utilidades de las pruebas de extremo a extremo: `fetch` con cookies (como un navegador) y acceso con credenciales por entorno. */
export const URL_BASE = process.env.SPABILA_E2E_URL
const EMAIL = process.env.SPABILA_E2E_EMAIL ?? ''
const PASSWORD = process.env.SPABILA_E2E_PASSWORD ?? ''

const jar = new Map<string, string>()
const cookieHeader = () => [...jar].map(([k, v]) => `${k}=${v}`).join('; ')

export function installBrowserLikeFetch(base: string) {
  const realFetch = globalThis.fetch
  globalThis.fetch = (async (path: string, init: RequestInit = {}) => {
    const res = await realFetch(base + path, {
      ...init,
      headers: { ...(init.headers as Record<string, string>), Cookie: cookieHeader() },
    })
    for (const line of res.headers.getSetCookie()) {
      const [pair] = line.split(';')
      const i = pair.indexOf('=')
      jar.set(pair.slice(0, i), pair.slice(i + 1))
    }
    return res
  }) as typeof fetch
  Object.defineProperty(globalThis, 'document', { value: { get cookie() { return cookieHeader() } }, configurable: true })
}

/** Instala el `fetch` con cookies y abre sesión (la primera petición hace que la API fije la cookie CSRF). */
export async function signIn(firstRequest: () => Promise<unknown>) {
  installBrowserLikeFetch(URL_BASE!)
  await firstRequest().catch(() => undefined)
  await createUseCases().authenticateUser.execute({ email: EMAIL, password: PASSWORD })
}
