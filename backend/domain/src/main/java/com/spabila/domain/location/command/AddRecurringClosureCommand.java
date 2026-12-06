package com.spabila.domain.location.command;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/** Fechas y horas en hora local del lugar. {@code validFrom}/{@code validUntil} son opcionales. */
public record AddRecurringClosureCommand(long locationId, Set<DayOfWeek> days, LocalTime start, LocalTime end,
                                         LocalDate validFrom, LocalDate validUntil, String reason) {
}
