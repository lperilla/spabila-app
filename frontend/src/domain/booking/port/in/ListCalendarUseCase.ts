import type { ListCalendarQuery } from '../../command'
import type { CalendarEntry } from '../../model'

export interface ListCalendarUseCase {
  execute(query: ListCalendarQuery): Promise<readonly CalendarEntry[]>
}
