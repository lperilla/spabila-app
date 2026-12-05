import type { GetSiteInfoUseCase } from '@/domain/site/port/in/GetSiteInfoUseCase'
import type { SitePort } from '@/domain/site/port/out/SitePort'

export const getSiteInfoUseCase = (site: SitePort): GetSiteInfoUseCase => ({
  execute: () => site.get(),
})
