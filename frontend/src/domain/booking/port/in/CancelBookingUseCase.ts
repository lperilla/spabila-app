export interface CancelBookingUseCase {
  execute(bookingId: number): Promise<void>
}
