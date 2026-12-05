/** Identidad de spabila: dos trazos que forman una S (turquesa y azul profundo) y el lema «Tu espacio, tu momento.». */

type Tone = 'color' | 'light'

/** `color` para fondos claros; `light` (turquesa y blanco) para fondos azul profundo. */
export function LogoMark({ tone = 'color', className = 'size-8' }: { tone?: Tone; className?: string }) {
  return (
    <svg viewBox="14 4 132 128" className={className} aria-hidden="true" focusable="false">
      <g fill="none" strokeLinecap="round" strokeLinejoin="round" strokeWidth="24">
        <path d="M 28,72 C 43,66 66,60 91,48 C 108,40 122,29 132,18" stroke="#16B8B5" />
        <path d="M 28,118 C 46,101 68,94 91,82 C 108,74 122,63 132,52" stroke={tone === 'light' ? '#FFFFFF' : '#102D50'} />
      </g>
    </svg>
  )
}

/** Marca con el nombre en minúsculas, como en la identidad. El nombre accesible es el texto «spabila». */
export function Logo({ tone = 'color', size = 'md' }: { tone?: Tone; size?: 'md' | 'lg' }) {
  const big = size === 'lg'
  return (
    <span className="inline-flex items-center gap-2">
      <LogoMark tone={tone} className={big ? 'size-14' : 'size-8'} />
      <span
        className={`font-brand font-semibold tracking-tighter ${big ? 'text-5xl' : 'text-2xl'} ${
          tone === 'light' ? 'text-white' : 'text-brand-600'
        }`}
      >
        spabila
      </span>
    </span>
  )
}
