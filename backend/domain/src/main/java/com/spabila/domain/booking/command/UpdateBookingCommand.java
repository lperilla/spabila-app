package com.spabila.domain.booking.command;

import java.time.Instant;

/**
 * Mueve una reserva futura a otra sala, día u hora (o cambia su motivo). {@code color} y {@code emoji} sustituyen a
 * los actuales: null los quita, así que quien edita otros campos debe reenviar los que ya tenía.
 */
public record UpdateBookingCommand(long actorId, long bookingId, long spaceId, Instant start, Instant end,
                                   String reason, String color, String emoji) {

    public UpdateBookingCommand(long actorId, long bookingId, long spaceId, Instant start, Instant end,
                                String reason) {
        this(actorId, bookingId, spaceId, start, end, reason, null, null);
    }
}
