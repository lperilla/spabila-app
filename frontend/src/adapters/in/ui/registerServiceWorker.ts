/**
 * Registra el service worker (/sw.js) que hace la aplicación instalable. Solo en producción: en desarrollo
 * una caché de recursos estorbaría. Si no se puede registrar, la aplicación funciona igual, solo sin instalarse.
 */
export function registerServiceWorker() {
  if (!import.meta.env.PROD || !('serviceWorker' in navigator)) return
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => undefined)
  })
}
