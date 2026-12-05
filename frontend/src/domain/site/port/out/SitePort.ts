import type { SetSiteLogoCommand, UpdateSiteNameCommand } from '../../command'
import type { SiteInfo } from '../../model'

/** Identidad del sitio: lectura pública, escritura de administradores. */
export interface SitePort {
  get(): Promise<SiteInfo>
  updateName(command: UpdateSiteNameCommand): Promise<SiteInfo>
  setLogo(command: SetSiteLogoCommand): Promise<SiteInfo>
  removeLogo(): Promise<SiteInfo>
}
