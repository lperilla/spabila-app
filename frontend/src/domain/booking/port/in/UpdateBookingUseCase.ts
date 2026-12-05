import type { UpdateBookingCommand } from '../../command'

export interface UpdateBookingUseCase {
  execute(command: UpdateBookingCommand): Promise<void>
}
