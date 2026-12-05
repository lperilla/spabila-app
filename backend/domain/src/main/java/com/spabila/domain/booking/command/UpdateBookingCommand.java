package com.spabila.domain.booking.command;

import java.time.Instant;

/** Mueve una reserva futura a otra sala, día u hora (o cambia su motivo). */
public record UpdateBookingCommand(long actorId, long bookingId, long spaceId, Instant start, Instant end,
                                   String reason) {
}
