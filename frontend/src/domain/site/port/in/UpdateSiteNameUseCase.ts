import type { UpdateSiteNameCommand } from '../../command'
import type { SiteInfo } from '../../model'

export interface UpdateSiteNameUseCase {
  execute(command: UpdateSiteNameCommand): Promise<SiteInfo>
}
