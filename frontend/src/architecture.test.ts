import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join } from 'node:path'
import { describe, expect, it } from 'vitest'

/** Equivalente a las reglas de ArchUnit del backend: las capas solo pueden importar lo que les toca. */
const SRC = __dirname

function files(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name)
    if (statSync(path).isDirectory()) return files(path)
    return /\.(ts|tsx)$/.test(name) && !/\.test\.tsx?$/.test(name) ? [path] : []
  })
}

function importsOf(file: string): string[] {
  const source = readFileSync(file, 'utf8')
  return [...source.matchAll(/from\s+'([^']+)'/g)].map((m) => m[1])
}

function violations(layer: string, forbidden: RegExp[]): string[] {
  return files(join(SRC, layer)).flatMap((file) =>
    importsOf(file)
      .filter((imp) => forbidden.some((re) => re.test(imp)))
      .map((imp) => `${file.replace(SRC, 'src')} importa ${imp}`),
  )
}

const FRAMEWORK = [/^react($|\/)/, /^react-dom/, /^lucide-react/]
const OUTER = [/adapters\//, /bootstrap\//, /\/api$/, /^\.\.?\/.*\/(adapters|bootstrap)\//]

describe('arquitectura hexagonal del frontend', () => {
  it('domain no depende de React, de adaptadores, de application ni de bootstrap', () => {
    expect(violations('domain', [...FRAMEWORK, ...OUTER, /application\//])).toEqual([])
  })

  it('domain y application no usan fetch, window, document ni localStorage', () => {
    const offenders = [...files(join(SRC, 'domain')), ...files(join(SRC, 'application'))].filter((f) =>
      /\b(fetch\(|window\.|document\.|localStorage|sessionStorage)/.test(readFileSync(f, 'utf8')),
    )
    expect(offenders).toEqual([])
  })

  it('domain y application no usan new Date() ni Date.now() sin reloj (el instante lo aporta quien llama)', () => {
    const offenders = [...files(join(SRC, 'domain')), ...files(join(SRC, 'application'))].filter((f) =>
      /new Date\(\)|Date\.now\(\)/.test(readFileSync(f, 'utf8')),
    )
    expect(offenders).toEqual([])
  })

  it('application no depende de React ni de adaptadores', () => {
    expect(violations('application', [...FRAMEWORK, ...OUTER])).toEqual([])
  })

  it('los adaptadores de salida no dependen de React ni de la UI', () => {
    expect(violations('adapters/out', [...FRAMEWORK, /adapters\/in/, /application\//])).toEqual([])
  })

  it('la UI de reservas no importa adaptadores de salida ni application (usa los casos de uso del contexto)', () => {
    expect(violations('adapters/in', [/adapters\/out/, /application\//])).toEqual([])
  })

  it('ningún componente llama a fetch directamente: solo adapters/out/http-api', () => {
    const offenders = files(join(SRC, 'adapters/in')).filter((f) =>
      /\bfetch\(/.test(readFileSync(f, 'utf8')),
    )
    expect(offenders).toEqual([])
  })
})
