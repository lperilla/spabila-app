import type { SetSiteLogoCommand } from '../../command'
import type { SiteInfo } from '../../model'

export interface SetSiteLogoUseCase {
  execute(command: SetSiteLogoCommand): Promise<SiteInfo>
}
