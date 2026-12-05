import type { UpdateSiteNameUseCase } from '@/domain/site/port/in/UpdateSiteNameUseCase'
import type { SitePort } from '@/domain/site/port/out/SitePort'

export const updateSiteNameUseCase = (site: SitePort): UpdateSiteNameUseCase => ({
  execute: (command) => site.updateName(command),
})
