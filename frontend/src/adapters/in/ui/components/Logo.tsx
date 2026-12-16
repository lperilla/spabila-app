import type { SiteInfo } from '@/domain/site/model'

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

/**
 * Identidad de la compañía del sitio (logo y/o nombre), que va junto a la marca de spabila.
 * Con nombre, la imagen es decorativa; sin él, la imagen lleva el texto alternativo. En móvil el nombre
 * solo lo leen los lectores de pantalla, para que la cabecera quepa.
 */
function SiteIdentity({ site, tone, big }: { site: SiteInfo; tone: Tone; big: boolean }) {
  if (!site.logoUrl && !site.name) return null
  const light = tone === 'light'
  return (
    <>
      <span
        aria-hidden="true"
        className={`w-px ${light ? 'bg-white/30' : 'bg-slate-300'} ${big ? 'hidden h-12 sm:block' : 'h-8'}`}
      />
      {site.logoUrl && (
        // En fondos oscuros va sobre una pastilla blanca: un logo oscuro o transparente seguiría viéndose.
        <img
          src={site.logoUrl}
          alt={site.name ? '' : 'Logo del sitio'}
          className={`w-auto object-contain ${big ? 'max-h-14' : 'max-h-8'} ${
            light ? 'rounded-lg bg-white p-1' : ''
          }`}
        />
      )}
      {site.name && (
        <span
          className={`font-semibold ${
            // Portada y acceso: el nombre se ve siempre y completo, centrado y en varias líneas si hace falta.
            // Cabecera: junto al icono solo en pantallas anchas, en hasta dos líneas (sin cortarlo con «…»).
            big
              ? 'max-w-full text-balance text-center text-xl'
              : 'sr-only text-base leading-tight sm:not-sr-only sm:line-clamp-2 sm:max-w-[min(20rem,40vw)]'
          } ${light ? 'text-white' : 'text-slate-700'}`}
        >
          {site.name}
        </span>
      )}
    </>
  )
}

/**
 * Marca con el nombre en minúsculas, como en la identidad, y, si el sitio la tiene, la de su compañía al lado.
 * El nombre accesible es el texto «spabila».
 */
export function Logo({
  tone = 'color',
  size = 'md',
  site = {},
  compact = false,
}: {
  tone?: Tone
  size?: 'md' | 'lg'
  site?: SiteInfo
  /** Solo el icono de spabila junto a la compañía; sin compañía vuelve a mostrar el nombre para no quedar anónimo. */
  compact?: boolean
}) {
  const big = size === 'lg'
  const hideWordmark = compact && Boolean(site.logoUrl || site.name)
  return (
    <span
      className={
        big
          ? 'inline-flex max-w-full flex-wrap items-center justify-center gap-x-3 gap-y-3'
          : 'inline-flex items-center gap-3'
      }
    >
      <span className="inline-flex items-center gap-2">
        <LogoMark tone={tone} className={big ? 'size-14' : compact ? 'size-9' : 'size-8'} />
        <span
          className={`font-brand font-semibold tracking-tighter ${hideWordmark ? 'sr-only' : ''} ${
            big ? 'text-5xl' : 'text-2xl'
          } ${tone === 'light' ? 'text-white' : 'text-brand-600'}`}
        >
          spabila
        </span>
      </span>
      <SiteIdentity site={site} tone={tone} big={big} />
    </span>
  )
}
