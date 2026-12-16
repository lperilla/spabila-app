/** Emojis habituales que ofrece el selector. Son sugerencias: no son categorías y la persona puede usar cualquier otro. */
export const SUGGESTED_EMOJIS: readonly string[] = [
  '🙏', '⛪', '📖', '👥', '🎉', '🛠️', '☕', '🎵', '❤️', '📅',
  '🍽️', '🎓', '🧒', '🤝', '📣', '🎭', '⚽', '🧹', '💡', '🕊️',
]

export const MAX_EMOJI_LENGTH = 32

const ZWJ = 0x200d

const isRegionalIndicator = (cp: number) => cp >= 0x1f1e6 && cp <= 0x1f1ff

const isExtender = (cp: number) =>
  cp === 0xfe0e ||
  cp === 0xfe0f ||
  cp === 0x20e3 ||
  (cp >= 0x1f3fb && cp <= 0x1f3ff) ||
  (cp >= 0xe0020 && cp <= 0xe007f) ||
  /^[\p{Mn}\p{Me}]$/u.test(String.fromCodePoint(cp))

/** Un único grupo percibido: base con extensores, unida o no con otras mediante ZWJ, o una bandera. */
function isSingleCluster(text: string): boolean {
  const cps = Array.from(text, (c) => c.codePointAt(0) as number)
  let i = isRegionalIndicator(cps[0]) && cps.length > 1 && isRegionalIndicator(cps[1]) ? 2 : 1
  while (i < cps.length) {
    if (cps[i] === ZWJ) {
      if (i + 1 >= cps.length) return false
      i += 2
    } else if (isExtender(cps[i])) {
      i++
    } else {
      return false
    }
  }
  return true
}

/**
 * ¿Es un único emoji? Misma regla que `BookingEmoji.java`: un solo carácter percibido (admite secuencias compuestas),
 * sin espacios ni controles, ni una letra o signo ASCII suelto. No comprueba que esté en la lista oficial de Unicode.
 */
export function isSingleEmoji(text: string): boolean {
  if (text.length === 0 || text.length > MAX_EMOJI_LENGTH) return false
  if (/[\p{Cc}\p{Z}\s]/u.test(text)) return false
  const cps = Array.from(text)
  if (/^\p{L}/u.test(cps[0])) return false
  if (cps.length === 1 && (cps[0].codePointAt(0) as number) < 0x80) return false
  return isSingleCluster(text)
}

/** Texto escrito por la persona → emoji válido, `undefined` si está vacío o `null` si no es un único emoji. */
export function parseEmoji(input: string): string | undefined | null {
  const text = input.trim()
  if (text === '') return undefined
  return isSingleEmoji(text) ? text : null
}
