import { useEffect, useState } from 'react'
import type { SiteInfo } from '@/domain/site/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'

const EMPTY: SiteInfo = {}

/**
 * Identidad pública del sitio (nombre y logo). Si no se puede leer, la app sigue con solo la marca de spabila.
 * `setSite` guarda el resultado de una edición del administrador sin volver a pedirlo.
 */
export function useSiteInfo() {
  const { getSiteInfo } = useUseCases()
  const [site, setSite] = useState<SiteInfo>(EMPTY)

  useEffect(() => {
    getSiteInfo.execute().then(setSite).catch(() => setSite(EMPTY))
  }, [getSiteInfo])

  return { site, setSite }
}
