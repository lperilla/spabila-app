package com.spabila.domain.booking.command;

import java.time.Instant;

public record CreateBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason) {
}
