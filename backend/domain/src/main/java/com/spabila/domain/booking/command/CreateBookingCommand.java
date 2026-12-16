package com.spabila.domain.booking.command;

import java.time.Instant;

/** {@code color} y {@code emoji} son opcionales (null = sin personalizar). */
public record CreateBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason,
                                   String color, String emoji) {

    public CreateBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason) {
        this(userId, spaceId, start, end, reason, null, null);
    }
}
