/**
 * Política de contraseñas, igual que `PasswordPolicy.java` del backend (la autoridad es el servidor; esto es ayuda al
 * formulario). De 10 a 72 bytes UTF-8, con mayúscula, minúscula, número y carácter especial, sin ser muy común ni
 * contener el correo o el nombre. Si cambia una regla, cambiarla en las dos.
 */
export const PASSWORD_LIMITS = { min: 10, maxBytes: 72 } as const

export type PasswordIssue =
  | 'TOO_SHORT'
  | 'TOO_LONG'
  | 'NO_UPPERCASE'
  | 'NO_LOWERCASE'
  | 'NO_DIGIT'
  | 'NO_SPECIAL'
  | 'TOO_COMMON'
  | 'CONTAINS_PERSONAL_DATA'

export interface PasswordOwner {
  readonly email?: string
  readonly fullName?: string
}

/** Longitud mínima de un trozo del correo o del nombre para considerarlo dato personal. */
const MIN_PERSONAL_PIECE = 4

/** Contraseñas y raíces muy comunes, ya sin tildes ni signos. Una raíz también se rechaza con cifras detrás. */
const COMMON: ReadonlySet<string> = new Set([
  'password', 'passw0rd', 'contrasena', 'contrasenia', 'clave', 'secreto', 'secret',
  'qwerty', 'qwertyuiop', 'qwertyuiopasdf', 'asdfghjkl', 'zxcvbnm', 'azerty',
  'abcdefghij', 'abcdefgh', 'abc', 'admin', 'administrador', 'administrator', 'root',
  'welcome', 'bienvenido', 'letmein', 'iloveyou', 'teamo', 'tequiero', 'monkey', 'dragon',
  'football', 'futbol', 'master', 'login', 'usuario', 'user', 'test', 'prueba',
  'spabila', 'reservas', 'reserva', 'sala', 'oficina', 'madrid', 'barcelona',
  '1234567890', '123456789', '12345678', '0123456789', '1q2w3e4r', '1qaz2wsx',
])

/** Minúsculas, sin tildes y solo letras y cifras: «Contraseña-1» y «contrasena1» son lo mismo. */
const simplify = (text: string): string =>
  text
    .toLowerCase()
    .normalize('NFD')
    .replace(/[^\p{L}\p{N}]/gu, '') // las marcas de tildes (\p{M}) tampoco son letras ni cifras

const stripTrailingDigits = (text: string): string => text.replace(/\d+$/, '')

const containsPersonalData = (simplePassword: string, owner: PasswordOwner): boolean => {
  const pieces: string[] = []
  if (owner.email) pieces.push(simplify(owner.email.split('@')[0]))
  if (owner.fullName) pieces.push(...owner.fullName.trim().split(/\s+/).map(simplify))
  return pieces.some((piece) => piece.length >= MIN_PERSONAL_PIECE && simplePassword.includes(piece))
}

/**
 * Devuelve lo que incumple la contraseña (vacío si es válida). Igual que el servidor, las reglas de forma van antes que
 * las de contenido: si falla la longitud no se evalúa lo demás.
 */
export function checkPassword(password: string, owner: PasswordOwner = {}): readonly PasswordIssue[] {
  if ([...password].length < PASSWORD_LIMITS.min) return ['TOO_SHORT']
  if (new TextEncoder().encode(password).length > PASSWORD_LIMITS.maxBytes) return ['TOO_LONG']
  const checklist = passwordChecklist(password)
  const issues: PasswordIssue[] = []
  if (!checklist.uppercase) issues.push('NO_UPPERCASE')
  if (!checklist.lowercase) issues.push('NO_LOWERCASE')
  if (!checklist.digit) issues.push('NO_DIGIT')
  if (!checklist.special) issues.push('NO_SPECIAL')
  if (issues.length > 0) return issues
  const simple = simplify(password)
  if (COMMON.has(simple) || COMMON.has(stripTrailingDigits(simple))) return ['TOO_COMMON']
  if (containsPersonalData(simple, owner)) return ['CONTAINS_PERSONAL_DATA']
  return []
}

export type PasswordRequirement = 'length' | 'uppercase' | 'lowercase' | 'digit' | 'special'

/** Qué requisitos de forma cumple ya la contraseña, uno por uno (para la lista que se ve mientras se escribe). */
export function passwordChecklist(password: string): Readonly<Record<PasswordRequirement, boolean>> {
  return {
    length: [...password].length >= PASSWORD_LIMITS.min,
    uppercase: /\p{Lu}/u.test(password),
    lowercase: /\p{Ll}/u.test(password),
    digit: /\p{Nd}/u.test(password),
    special: /[^\p{L}\p{N}\s]/u.test(password),
  }
}
