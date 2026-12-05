package com.spabila.domain.booking.command;

public record FinishBookingCommand(long actorId, long bookingId) {
}
