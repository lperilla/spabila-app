import type { SetSiteLogoCommand, UpdateSiteNameCommand } from '@/domain/site/command'
import type { SiteInfo } from '@/domain/site/model'
import type { SitePort } from '@/domain/site/port/out/SitePort'
import type { SiteDto } from './dto'
import type { HttpClient } from './HttpClient'

const toSite = (d: SiteDto): SiteInfo => ({
  name: d.name ?? undefined,
  logoUrl: d.hasLogo ? `/api/site/logo?v=${d.logoVersion ?? 0}` : undefined,
})

/** Adaptador de salida: implementa `SitePort` contra `/api/site` (lectura pública) y `/api/admin/site` (escritura). */
export class HttpSiteAdapter implements SitePort {
  constructor(private readonly http: HttpClient) {}

  async get(): Promise<SiteInfo> {
    return toSite(await this.http<SiteDto>('/api/site'))
  }

  async updateName(command: UpdateSiteNameCommand): Promise<SiteInfo> {
    return toSite(await this.http<SiteDto>('/api/admin/site', 'PUT', { name: command.name }))
  }

  async setLogo(command: SetSiteLogoCommand): Promise<SiteInfo> {
    const form = new FormData()
    form.append('file', command.logo, 'logo')
    return toSite(await this.http<SiteDto>('/api/admin/site/logo', 'PUT', form))
  }

  async removeLogo(): Promise<SiteInfo> {
    return toSite(await this.http<SiteDto>('/api/admin/site/logo', 'DELETE'))
  }
}
