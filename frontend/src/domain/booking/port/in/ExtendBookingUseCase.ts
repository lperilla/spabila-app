import type { ExtendBookingCommand } from '../../command'

export interface ExtendBookingUseCase {
  execute(command: ExtendBookingCommand): Promise<void>
}
