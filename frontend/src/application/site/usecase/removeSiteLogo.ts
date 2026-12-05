import type { RemoveSiteLogoUseCase } from '@/domain/site/port/in/RemoveSiteLogoUseCase'
import type { SitePort } from '@/domain/site/port/out/SitePort'

export const removeSiteLogoUseCase = (site: SitePort): RemoveSiteLogoUseCase => ({
  execute: () => site.removeLogo(),
})
