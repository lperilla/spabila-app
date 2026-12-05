import { useState } from 'react'

const initialsOf = (name: string) =>
  name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0].toUpperCase())
    .join('')

const SIZES = { sm: 'size-8 text-xs', md: 'size-11 text-sm', xl: 'size-24 text-3xl' } as const

/**
 * Foto de la persona o, si no la tiene (o no carga), sus iniciales. Es decorativa junto al nombre
 * (`alt` vacío); sola, como en el perfil, se le da un texto con `label`.
 */
export default function Avatar({
  name,
  src,
  size = 'md',
  label,
}: {
  name: string
  src?: string
  size?: keyof typeof SIZES
  label?: string
}) {
  // Se recuerda qué dirección falló: al subir otra foto la dirección cambia y se vuelve a intentar.
  const [failed, setFailed] = useState<string | null>(null)
  const box = `${SIZES[size]} shrink-0 rounded-full`
  if (src && failed !== src) {
    return (
      <img
        src={src}
        alt={label ?? ''}
        onError={() => setFailed(src)}
        className={`${box} border border-slate-200 object-cover`}
      />
    )
  }
  return (
    <span
      role={label ? 'img' : undefined}
      aria-label={label}
      aria-hidden={label ? undefined : true}
      className={`${box} grid place-items-center bg-brand-100 font-semibold text-brand-700`}
    >
      {initialsOf(name) || '?'}
    </span>
  )
}
