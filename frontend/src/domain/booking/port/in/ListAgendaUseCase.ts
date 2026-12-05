import type { ListAgendaQuery } from '../../command'
import type { BusySlot } from '../../model'

export interface ListAgendaUseCase {
  execute(query: ListAgendaQuery): Promise<readonly BusySlot[]>
}
