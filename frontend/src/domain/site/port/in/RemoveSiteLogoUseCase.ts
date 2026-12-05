import type { SiteInfo } from '../../model'

export interface RemoveSiteLogoUseCase {
  execute(): Promise<SiteInfo>
}
