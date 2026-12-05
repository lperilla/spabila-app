import type { CreateSpaceCommand, UpdateSpaceCommand } from '@/domain/space/command'
import type { ManagedSpace } from '@/domain/space/model'
import type { SpacePort } from '@/domain/space/port/out/SpacePort'
import type { ManagedSpaceDto } from './dto'
import type { HttpClient } from './HttpClient'

const toSpace = (d: ManagedSpaceDto): ManagedSpace => ({
  id: d.id,
  locationId: d.locationId,
  name: d.name,
  description: d.description,
  capacity: d.capacity,
  minBookingMinutes: d.minBookingMinutes,
  active: d.active,
})

const body = (c: CreateSpaceCommand) => ({
  locationId: c.locationId,
  name: c.name,
  description: c.description,
  capacity: c.capacity,
  minBookingMinutes: c.minBookingMinutes,
})

/** Adaptador de salida: implementa `SpacePort` contra `/api/admin/spaces`. */
export class HttpSpaceAdapter implements SpacePort {
  constructor(private readonly http: HttpClient) {}

  async list(): Promise<readonly ManagedSpace[]> {
    return (await this.http<ManagedSpaceDto[]>('/api/admin/spaces')).map(toSpace)
  }

  async create(command: CreateSpaceCommand): Promise<ManagedSpace> {
    return toSpace(await this.http<ManagedSpaceDto>('/api/admin/spaces', 'POST', body(command)))
  }

  async update(command: UpdateSpaceCommand): Promise<ManagedSpace> {
    return toSpace(await this.http<ManagedSpaceDto>(`/api/admin/spaces/${command.spaceId}`, 'PUT', body(command)))
  }

  async setActive(spaceId: number, active: boolean): Promise<ManagedSpace> {
    return toSpace(await this.http<ManagedSpaceDto>(`/api/admin/spaces/${spaceId}/active`, 'POST', { active }))
  }
}
