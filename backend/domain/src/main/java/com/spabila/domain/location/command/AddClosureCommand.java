package com.spabila.domain.location.command;

import java.time.Instant;

public record AddClosureCommand(long locationId, Instant start, Instant end, String reason) {
}
