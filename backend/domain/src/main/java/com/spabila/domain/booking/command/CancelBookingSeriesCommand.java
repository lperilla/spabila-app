package com.spabila.domain.booking.command;

/** Cancela la reserva indicada y todas las siguientes de su misma serie. */
public record CancelBookingSeriesCommand(long actorId, long bookingId) {
}
