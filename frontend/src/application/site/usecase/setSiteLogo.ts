import type { SetSiteLogoUseCase } from '@/domain/site/port/in/SetSiteLogoUseCase'
import type { SitePort } from '@/domain/site/port/out/SitePort'

export const setSiteLogoUseCase = (site: SitePort): SetSiteLogoUseCase => ({
  execute: (command) => site.setLogo(command),
})
