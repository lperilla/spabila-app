export interface FinishBookingUseCase {
  execute(bookingId: number): Promise<void>
}
