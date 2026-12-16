import { useEffect, useRef } from 'react'

/** Parte de la API global de Cloudflare Turnstile que usamos. */
interface TurnstileApi {
  render(
    container: HTMLElement,
    options: {
      sitekey: string
      language: string
      callback: (token: string) => void
      'expired-callback': () => void
      'error-callback': () => void
    },
  ): string
  remove(widgetId: string): void
}

declare global {
  interface Window {
    turnstile?: TurnstileApi
  }
}

const SCRIPT_SRC = 'https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit'
let scriptLoading: Promise<void> | null = null

/** Carga el script de Cloudflare una sola vez; si falla, el siguiente intento lo vuelve a pedir. */
function loadTurnstile(): Promise<void> {
  if (window.turnstile) return Promise.resolve()
  scriptLoading ??= new Promise<void>((resolve, reject) => {
    const script = document.createElement('script')
    script.src = SCRIPT_SRC
    script.async = true
    script.defer = true
    script.onload = () => resolve()
    script.onerror = () => {
      scriptLoading = null
      script.remove()
      reject(new Error('No se pudo cargar el captcha'))
    }
    document.head.appendChild(script)
  })
  return scriptLoading
}

/**
 * Captcha de Cloudflare Turnstile. `onToken` recibe el token al resolverlo y `null` cuando caduca o falla;
 * `onUnavailable` avisa si el script no se pudo cargar (p. ej. bloqueador de contenido). El token es de un solo
 * uso: para volver a intentarlo, quien lo usa vuelve a montar el widget cambiando su `key`.
 */
export default function TurnstileWidget({
  siteKey,
  onToken,
  onUnavailable,
}: {
  siteKey: string
  onToken: (token: string | null) => void
  onUnavailable: () => void
}) {
  const container = useRef<HTMLDivElement>(null)
  const callbacks = useRef({ onToken, onUnavailable })
  callbacks.current = { onToken, onUnavailable }

  useEffect(() => {
    let widgetId: string | undefined
    let cancelled = false
    loadTurnstile()
      .then(() => {
        if (cancelled || !container.current || !window.turnstile) return
        widgetId = window.turnstile.render(container.current, {
          sitekey: siteKey,
          language: 'es',
          callback: (token) => callbacks.current.onToken(token),
          'expired-callback': () => callbacks.current.onToken(null),
          'error-callback': () => callbacks.current.onToken(null),
        })
      })
      .catch(() => {
        if (!cancelled) callbacks.current.onUnavailable()
      })
    return () => {
      cancelled = true
      if (widgetId !== undefined) window.turnstile?.remove(widgetId)
    }
  }, [siteKey])

  return <div ref={container} role="group" aria-label="Comprobación de que eres una persona" className="min-h-[65px]" />
}
