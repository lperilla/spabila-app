package com.spabila.domain.booking.service;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeeklyRecurrenceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Test
    void repeatsEverySevenDays() {
        var first = new TimeInterval(Instant.parse("2027-01-11T11:00:00Z"), Instant.parse("2027-01-11T12:00:00Z"));

        List<TimeInterval> result = WeeklyRecurrence.occurrences(first, MADRID, 3);

        assertEquals(List.of(first,
                new TimeInterval(Instant.parse("2027-01-18T11:00:00Z"), Instant.parse("2027-01-18T12:00:00Z")),
                new TimeInterval(Instant.parse("2027-01-25T11:00:00Z"), Instant.parse("2027-01-25T12:00:00Z"))), result);
    }

    @Test
    void keepsLocalTimeAcrossDaylightSavingChange() {
        // 12:00 en Madrid (CET, UTC+1) el 20 mar 2027; el 28 mar cambia a CEST (UTC+2): 12:00 local = 10:00 UTC.
        var first = new TimeInterval(Instant.parse("2027-03-20T11:00:00Z"), Instant.parse("2027-03-20T12:00:00Z"));

        List<TimeInterval> result = WeeklyRecurrence.occurrences(first, MADRID, 2);

        assertEquals(Instant.parse("2027-03-27T11:00:00Z"), result.get(1).start());
        var afterChange = WeeklyRecurrence.occurrences(result.get(1), MADRID, 2).get(1);
        assertEquals(Instant.parse("2027-04-03T10:00:00Z"), afterChange.start());
        assertEquals(Instant.parse("2027-04-03T11:00:00Z"), afterChange.end());
    }

    @Test
    void rejectsCountsOutsideTheAllowedRange() {
        var first = new TimeInterval(Instant.parse("2027-01-11T11:00:00Z"), Instant.parse("2027-01-11T12:00:00Z"));
        for (int count : new int[]{0, 1, 53}) {
            var ex = assertThrows(RuleViolationException.class, () -> WeeklyRecurrence.occurrences(first, MADRID, count));
            assertEquals("INVALID_RECURRENCE", ex.code());
        }
    }
}
