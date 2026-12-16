import { existsSync, readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const publicFile = (name: string) => new URL(`../public/${name}`, import.meta.url)
const manifest = JSON.parse(readFileSync(publicFile('manifest.webmanifest'), 'utf8')) as {
  name: string
  start_url: string
  scope: string
  display: string
  theme_color: string
  icons: { src: string; sizes: string; purpose: string }[]
}

describe('aplicación instalable (PWA)', () => {
  it('el manifiesto cumple lo que piden los navegadores para ofrecer la instalación', () => {
    expect(manifest.name).toBe('spabila')
    expect(manifest.display).toBe('standalone')
    expect(manifest.start_url).toBe('/')
    expect(manifest.scope).toBe('/')
    const sizes = (purpose: string) => manifest.icons.filter((i) => i.purpose === purpose).map((i) => i.sizes)
    expect(sizes('any')).toEqual(expect.arrayContaining(['192x192', '512x512']))
    expect(sizes('maskable')).toEqual(expect.arrayContaining(['192x192', '512x512']))
  })

  it('todos los iconos del manifiesto existen', () => {
    for (const icon of manifest.icons) {
      expect(existsSync(publicFile(icon.src.slice(1))), icon.src).toBe(true)
    }
    expect(existsSync(publicFile('icons/apple-touch-icon.png'))).toBe(true)
  })

  it('la página enlaza el manifiesto, el icono de iOS y el mismo color de tema', () => {
    const html = readFileSync(new URL('../index.html', import.meta.url), 'utf8')
    expect(html).toContain('rel="manifest" href="/manifest.webmanifest"')
    expect(html).toContain('rel="apple-touch-icon" href="/icons/apple-touch-icon.png"')
    expect(html).toContain(`name="theme-color" content="${manifest.theme_color}"`)
  })

  it('el service worker nunca intercepta la API ni guarda datos de usuario', () => {
    const sw = readFileSync(publicFile('sw.js'), 'utf8')
    expect(sw).toContain("url.pathname.startsWith('/api/')")
    expect(sw).toContain("request.method !== 'GET'")
    expect(sw).toContain("url.origin !== self.location.origin")
  })
})
