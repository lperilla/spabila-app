import type {
  AddClosureCommand,
  AddRecurringClosureCommand,
  RemoveClosureCommand,
  RemoveRecurringClosureCommand,
} from '@/domain/location/command'
import type { Closure, RecurringClosure } from '@/domain/location/model'
import type { ClosurePort } from '@/domain/location/port/out/ClosurePort'
import type { ClosureDto, RecurringClosureDto } from './dto'
import { toRecurringClosure } from './HttpCatalogAdapter'
import type { HttpClient } from './HttpClient'

const toClosure = (d: ClosureDto): Closure => ({ id: d.id, start: d.start, end: d.end, reason: d.reason })

const toRecurring = (d: RecurringClosureDto): RecurringClosure => ({ id: d.id, ...toRecurringClosure(d) })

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

  async listRecurring(locationId: number): Promise<readonly RecurringClosure[]> {
    return (await this.http<RecurringClosureDto[]>(`/api/admin/locations/${locationId}/recurring-closures`)).map(
      toRecurring,
    )
  }

  async addRecurring(command: AddRecurringClosureCommand): Promise<RecurringClosure> {
    return toRecurring(
      await this.http<RecurringClosureDto>(`/api/admin/locations/${command.locationId}/recurring-closures`, 'POST', {
        days: command.days,
        start: command.start,
        end: command.end,
        validFrom: command.validFrom || undefined,
        validUntil: command.validUntil || undefined,
        reason: command.reason || undefined,
      }),
    )
  }

  async removeRecurring(command: RemoveRecurringClosureCommand): Promise<void> {
    await this.http<null>(`/api/admin/locations/${command.locationId}/recurring-closures/${command.closureId}`, 'DELETE')
  }
}
