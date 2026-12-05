import type { CreateLocationCommand, UpdateLocationCommand } from '@/domain/location/command'
import type { ManagedLocation } from '@/domain/location/model'
import type { LocationPort } from '@/domain/location/port/out/LocationPort'
import type { ManagedLocationDto } from './dto'
import type { HttpClient } from './HttpClient'

const toLocation = (d: ManagedLocationDto): ManagedLocation => ({
  id: d.id,
  name: d.name,
  description: d.description,
  address: d.address,
  timezone: d.timezone,
  active: d.active,
})

const body = (c: CreateLocationCommand) => ({
  name: c.name,
  description: c.description,
  address: c.address,
  timezone: c.timezone,
})

/** Adaptador de salida: implementa `LocationPort` contra `/api/admin/locations`. */
export class HttpLocationAdapter implements LocationPort {
  constructor(private readonly http: HttpClient) {}

  async list(): Promise<readonly ManagedLocation[]> {
    return (await this.http<ManagedLocationDto[]>('/api/admin/locations')).map(toLocation)
  }

  async create(command: CreateLocationCommand): Promise<ManagedLocation> {
    return toLocation(await this.http<ManagedLocationDto>('/api/admin/locations', 'POST', body(command)))
  }

  async update(command: UpdateLocationCommand): Promise<ManagedLocation> {
    return toLocation(
      await this.http<ManagedLocationDto>(`/api/admin/locations/${command.locationId}`, 'PUT', body(command)),
    )
  }

  async setActive(locationId: number, active: boolean): Promise<ManagedLocation> {
    return toLocation(
      await this.http<ManagedLocationDto>(`/api/admin/locations/${locationId}/active`, 'POST', { active }),
    )
  }
}
