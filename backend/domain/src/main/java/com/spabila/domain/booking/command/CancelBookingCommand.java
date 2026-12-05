package com.spabila.domain.booking.command;

public record CancelBookingCommand(long actorId, long bookingId) {
}
