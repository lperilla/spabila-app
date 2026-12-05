import type { AddClosureCommand, RemoveClosureCommand } from '@/domain/location/command'
import type { Closure } from '@/domain/location/model'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'
import type { ClosureDto } from './dto'
import type { HttpClient } from './HttpClient'

const toClosure = (d: ClosureDto): Closure => ({ id: d.id, start: d.start, end: d.end, reason: d.reason })

/** Adaptador de salida: implementa `ClosurePort` contra `/api/admin/locations/{id}/closures`. */
export class HttpClosureAdapter implements ClosurePort {
  constructor(private readonly http: HttpClient) {}

  async list(locationId: number): Promise<readonly Closure[]> {
    return (await this.http<ClosureDto[]>(`/api/admin/locations/${locationId}/closures`)).map(toClosure)
  }

  async add(command: AddClosureCommand): Promise<Closure> {
    return toClosure(
      await this.http<ClosureDto>(`/api/admin/locations/${command.locationId}/closures`, 'POST', {
        start: command.start.toISOString(),
        end: command.end.toISOString(),
        reason: command.reason || undefined,
      }),
    )
  }

  async remove(command: RemoveClosureCommand): Promise<void> {
    await this.http<null>(`/api/admin/locations/${command.locationId}/closures/${command.closureId}`, 'DELETE')
  }
}
