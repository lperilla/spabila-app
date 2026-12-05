package com.spabila.domain.booking.command;

import java.time.Instant;

public record ListSpaceAgendaQuery(long spaceId, Instant from, Instant to) {
}
