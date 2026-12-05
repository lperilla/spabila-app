package com.spabila.domain.booking.command;

import java.time.Instant;

/** @param spaceId opcional: si es null se devuelven todos los espacios del lugar */
public record ListCalendarQuery(long viewerId, long locationId, Long spaceId, Instant from, Instant to) {
}
