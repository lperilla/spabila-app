/** Identidad pública del sitio: nombre de la compañía y logo, ambos opcionales. */
export interface SiteInfo {
  readonly name?: string
  /** Dirección de la imagen (incluye la versión para no ver un logo antiguo de la caché). */
  readonly logoUrl?: string
}

export const SITE_LIMITS = { name: 100 } as const
