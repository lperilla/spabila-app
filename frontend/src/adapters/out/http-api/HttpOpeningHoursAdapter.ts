import type { ReplaceOpeningHoursCommand } from '@/domain/location/command'
import type { OpeningHoursPort } from '@/domain/location/port/out/OpeningHoursPort'
import type { Day, Slot } from '@/domain/shared/time'
import type { SlotDto } from './dto'
import type { HttpClient } from './HttpClient'

const toSlot = (d: SlotDto): Slot => ({ day: d.day as Day, open: d.open, close: d.close })

/** Adaptador de salida: implementa `OpeningHoursPort` contra `/api/admin/locations/{id}/hours`. */
export class HttpOpeningHoursAdapter implements OpeningHoursPort {
  constructor(private readonly http: HttpClient) {}

  async get(locationId: number): Promise<readonly Slot[]> {
    return (await this.http<SlotDto[]>(`/api/admin/locations/${locationId}/hours`)).map(toSlot)
  }

  async replace(command: ReplaceOpeningHoursCommand): Promise<readonly Slot[]> {
    const slots = command.slots.map((s) => ({ day: s.day, open: s.open, close: s.close }))
    return (
      await this.http<SlotDto[]>(`/api/admin/locations/${command.locationId}/hours`, 'PUT', { slots })
    ).map(toSlot)
  }
}
