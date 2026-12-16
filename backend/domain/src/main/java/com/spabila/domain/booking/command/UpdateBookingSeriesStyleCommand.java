package com.spabila.domain.booking.command;

/**
 * Aplica motivo, color y emoji de la reserva indicada a las siguientes de su misma serie. {@code reason}, {@code color}
 * y {@code emoji} sustituyen a los actuales: null los quita.
 */
public record UpdateBookingSeriesStyleCommand(long actorId, long bookingId, String reason, String color,
                                              String emoji) {
}
