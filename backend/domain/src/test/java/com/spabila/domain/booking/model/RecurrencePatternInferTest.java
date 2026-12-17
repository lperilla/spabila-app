package com.spabila.domain.booking.model;

import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecurrencePatternInferTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final TimeInterval FIRST = new TimeInterval(Instant.parse("2027-01-11T11:00:00Z"),
            Instant.parse("2027-01-11T12:00:00Z")); // lunes 12:00 Madrid

    private static List<TimeInterval> generate(RecurrencePattern pattern) {
        return pattern.occurrences(FIRST, MADRID);
    }

    @Test
    void infersWeeklyEveryTwoWeeksAndMultipleDays() {
        var original = new RecurrencePattern(2, Set.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), 8, null);

        var inferred = RecurrencePattern.infer(generate(original), MADRID).orElseThrow();

        assertEquals(2, inferred.intervalWeeks());
        assertEquals(Set.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), inferred.daysOfWeek());
        assertEquals(generate(original), inferred.occurrences(FIRST, MADRID));
    }

    @Test
    void infersTheSimpleWeeklySeries() {
        var inferred = RecurrencePattern.infer(generate(RecurrencePattern.weekly(5)), MADRID).orElseThrow();

        assertEquals(1, inferred.intervalWeeks());
        assertEquals(Set.of(DayOfWeek.MONDAY), inferred.daysOfWeek());
        assertEquals(LocalDate.of(2027, 2, 8), inferred.until());
    }

    @Test
    void anIrregularSeriesCannotBeInferred() {
        var all = generate(RecurrencePattern.weekly(5));
        var withHole = List.of(all.get(0), all.get(1), all.get(3), all.get(4)); // se canceló la tercera a mano

        assertTrue(RecurrencePattern.infer(withHole, MADRID).isEmpty());
        assertTrue(RecurrencePattern.infer(List.of(all.get(0)), MADRID).isEmpty());
    }
}
