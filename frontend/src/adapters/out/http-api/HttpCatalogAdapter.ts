import type { CatalogClosure, CatalogLocation, CatalogRecurringClosure } from '@/domain/location/model'
import type { CatalogPort } from '@/domain/location/port/out/CatalogPort'
import type { Day } from '@/domain/shared/time'
import type { CatalogClosureDto, CatalogLocationDto, CatalogRecurringClosureDto } from './dto'
import type { HttpClient } from './HttpClient'

const toLocation = (d: CatalogLocationDto): CatalogLocation => ({
  id: d.id,
  name: d.name,
  description: d.description,
  address: d.address,
  timezone: d.timezone,
  openingHours: d.openingHours.map((s) => ({ day: s.day as Day, open: s.open, close: s.close })),
  spaces: d.spaces.map((s) => ({
    id: s.id,
    name: s.name,
    description: s.description,
    capacity: s.capacity,
    minBookingMinutes: s.minBookingMinutes,
  })),
})

const toClosure = (d: CatalogClosureDto): CatalogClosure => ({ start: d.start, end: d.end, reason: d.reason ?? undefined })

export const toRecurringClosure = (d: CatalogRecurringClosureDto): CatalogRecurringClosure => ({
  days: d.days as Day[],
  start: d.start,
  end: d.end,
  validFrom: d.validFrom ?? undefined,
  validUntil: d.validUntil ?? undefined,
  reason: d.reason ?? undefined,
})

/** Adaptador de salida: implementa `CatalogPort` contra `/api/catalog`. */
export class HttpCatalogAdapter implements CatalogPort {
  constructor(private readonly http: HttpClient) {}

  async listCatalog(): Promise<readonly CatalogLocation[]> {
    return (await this.http<CatalogLocationDto[]>('/api/catalog')).map(toLocation)
  }

  async listClosures(locationId: number): Promise<readonly CatalogClosure[]> {
    return (await this.http<CatalogClosureDto[]>(`/api/catalog/locations/${locationId}/closures`)).map(toClosure)
  }

  async listRecurringClosures(locationId: number): Promise<readonly CatalogRecurringClosure[]> {
    return (await this.http<CatalogRecurringClosureDto[]>(`/api/catalog/locations/${locationId}/recurring-closures`)).map(
      toRecurringClosure,
    )
  }
}
