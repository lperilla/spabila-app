import type { SiteInfo } from '../../model'

export interface GetSiteInfoUseCase {
  execute(): Promise<SiteInfo>
}
