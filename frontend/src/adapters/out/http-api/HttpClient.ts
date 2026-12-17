import { DomainError } from '@/domain/shared/errors'

/** Función que hace una petición a la API y devuelve el cuerpo JSON ya interpretado. Los adaptadores la reciben por constructor. */
export type HttpClient = <T>(path: string, method?: string, body?: unknown) => Promise<T>

function csrfToken(): string | null {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)
  return match ? decodeURIComponent(match[1]) : null
}

/** Cliente real sobre `fetch`: añade el CSRF y traduce el `ProblemDetail` de error a un `DomainError` con su `code`. */
export const httpRequest: HttpClient = async <T>(path: string, method = 'GET', body?: unknown): Promise<T> => {
  // Con FormData el navegador pone el Content-Type con su `boundary`: no se fija a mano.
  const isForm = body instanceof FormData
  const headers: Record<string, string> = isForm ? {} : { 'Content-Type': 'application/json' }
  const token = csrfToken()
  if (method !== 'GET' && token) headers['X-XSRF-TOKEN'] = token

  const res = await fetch(path, {
    method,
    headers,
    body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
  })
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  if (!res.ok) {
    throw new DomainError(data?.detail ?? 'Error inesperado', data?.code, data?.bookingIds, data?.conflicts)
  }
  return data as T
}
