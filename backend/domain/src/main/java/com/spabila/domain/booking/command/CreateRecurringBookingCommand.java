package com.spabila.domain.booking.command;

import com.spabila.domain.booking.model.ConflictPolicy;
import com.spabila.domain.booking.model.RecurrencePattern;

import java.time.Instant;

/**
 * Serie de reservas: {@code start}/{@code end} son la hora de la primera y el {@code pattern} dice cómo se repite
 * (cada N semanas, en qué días de la semana y hasta cuándo).
 */
public record CreateRecurringBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason,
                                            RecurrencePattern pattern, String color, String emoji,
                                            ConflictPolicy conflictPolicy) {

    /** Con la política por defecto (todo o nada). */
    public CreateRecurringBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason,
                                         RecurrencePattern pattern, String color, String emoji) {
        this(userId, spaceId, start, end, reason, pattern, color, emoji, null);
    }

    /** Serie sin personalizar. */
    public CreateRecurringBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason,
                                         RecurrencePattern pattern) {
        this(userId, spaceId, start, end, reason, pattern, null, null);
    }

    /** Serie semanal de siempre: el mismo día y a la misma hora, {@code occurrences} veces en total. */
    public CreateRecurringBookingCommand(long userId, long spaceId, Instant start, Instant end, String reason,
                                         int occurrences) {
        this(userId, spaceId, start, end, reason, RecurrencePattern.weekly(occurrences));
    }
}
