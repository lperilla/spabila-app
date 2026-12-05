package com.spabila.domain.booking.command;

import java.time.Instant;

public record ExtendBookingCommand(long actorId, long bookingId, Instant newEnd) {
}
