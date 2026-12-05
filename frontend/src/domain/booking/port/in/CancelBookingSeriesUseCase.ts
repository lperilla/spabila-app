export interface CancelBookingSeriesUseCase {
  execute(bookingId: number): Promise<void>
}
