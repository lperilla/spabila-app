import { describe, expect, it } from 'vitest'
import { checkPassword, passwordChecklist } from './passwordPolicy'

const owner = { email: 'luis.perilla@correo.es', fullName: 'Luis Perilla' }

describe('checkPassword (misma regla que PasswordPolicy.java)', () => {
  it.each(['Tr3n-Azul-Sol', 'Abcdefg1!x', 'Mi gato come 3 peces!', 'Ñandú-Verde-7'])('acepta %s', (pw) =>
    expect(checkPassword(pw, owner)).toEqual([]),
  )

  it('rechaza menos de 10 caracteres', () => {
    expect(checkPassword('', owner)).toEqual(['TOO_SHORT'])
    expect(checkPassword('Abcdef1!x', owner)).toEqual(['TOO_SHORT'])
  })

  it('cuenta bytes, no caracteres, para el máximo', () => {
    expect(checkPassword('Aa1!' + 'x'.repeat(68), owner)).toEqual([])
    expect(checkPassword('Aa1!' + 'x'.repeat(69), owner)).toEqual(['TOO_LONG'])
    expect(checkPassword('Aa1!' + 'ñ'.repeat(36), owner)).toEqual(['TOO_LONG'])
  })

  it('indica todo lo que falta', () => {
    expect(checkPassword('abcdefghijkl', owner)).toEqual(['NO_UPPERCASE', 'NO_DIGIT', 'NO_SPECIAL'])
    expect(checkPassword('TR3N-AZUL-SOL', owner)).toEqual(['NO_LOWERCASE'])
    expect(checkPassword('Tren-Azul-Sol', owner)).toEqual(['NO_DIGIT'])
    expect(checkPassword('Tr3nAzulSol9', owner)).toEqual(['NO_SPECIAL'])
  })

  it('los espacios no son caracteres especiales', () => {
    expect(checkPassword('Tren azul sol 3', owner)).toEqual(['NO_SPECIAL'])
  })

  it('rechaza contraseñas comunes aunque lleven adornos', () => {
    for (const pw of ['Password1!', 'Password-123', 'Contraseña_2024', 'Qwerty123!!', 'Spabila-2026']) {
      expect(checkPassword(pw, owner)).toEqual(['TOO_COMMON'])
    }
  })

  it('rechaza el correo y las palabras del nombre, sin importar tildes ni mayúsculas', () => {
    expect(checkPassword('Luis.Perilla#99', owner)).toEqual(['CONTAINS_PERSONAL_DATA'])
    expect(checkPassword('Perilla-2024-x', owner)).toEqual(['CONTAINS_PERSONAL_DATA'])
    expect(checkPassword('Perillá-2024-x', { fullName: 'Luis Perilla' })).toEqual(['CONTAINS_PERSONAL_DATA'])
  })

  it('los trozos de menos de 4 letras no cuentan como dato personal', () => {
    expect(checkPassword('Ana-Verde-Sol-7', { email: 'ana@correo.es', fullName: 'Ana' })).toEqual([])
  })

  it('funciona sin correo ni nombre', () => {
    expect(checkPassword('Tr3n-Azul-Sol')).toEqual([])
  })

  it('passwordChecklist marca cada requisito por separado', () => {
    expect(passwordChecklist('')).toEqual({ length: false, uppercase: false, lowercase: false, digit: false, special: false })
    expect(passwordChecklist('Abc1!')).toEqual({ length: false, uppercase: true, lowercase: true, digit: true, special: true })
    expect(passwordChecklist('abcdefghij')).toEqual({ length: true, uppercase: false, lowercase: true, digit: false, special: false })
  })
})
