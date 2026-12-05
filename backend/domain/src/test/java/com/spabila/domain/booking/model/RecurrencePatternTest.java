package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecurrencePatternTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    // Lunes 11 de enero de 2027, 12:00-13:00 en Madrid (CET, UTC+1).
    private static final TimeInterval MONDAY = interval("2027-01-11T11:00:00Z", "2027-01-11T12:00:00Z");

    private static TimeInterval interval(String start, String end) {
        return new TimeInterval(Instant.parse(start), Instant.parse(end));
    }

    private static List<LocalDate> dates(List<TimeInterval> occurrences) {
        return occurrences.stream().map(i -> i.start().atZone(MADRID).toLocalDate()).toList();
    }

    @Test
    void weeklyWithoutDaysRepeatsOnTheWeekdayOfTheFirstBooking() {
        var result = RecurrencePattern.weekly(3).occurrences(MONDAY, MADRID);

        assertEquals(List.of(LocalDate.parse("2027-01-11"), LocalDate.parse("2027-01-18"), LocalDate.parse("2027-01-25")),
                dates(result));
        assertEquals(MONDAY, result.get(0));
    }

    @Test
    void everyOtherWeekSkipsTheWeeksInBetween() {
        var pattern = new RecurrencePattern(2, Set.of(DayOfWeek.MONDAY), 3, null);

        assertEquals(List.of(LocalDate.parse("2027-01-11"), LocalDate.parse("2027-01-25"), LocalDate.parse("2027-02-08")),
                dates(pattern.occurrences(MONDAY, MADRID)));
    }

    @Test
    void severalDaysPerWeekAreListedInOrder() {
        var pattern = new RecurrencePattern(1, Set.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), 5, null);

        assertEquals(List.of("2027-01-11", "2027-01-13", "2027-01-15", "2027-01-18", "2027-01-20"),
                dates(pattern.occurrences(MONDAY, MADRID)).stream().map(LocalDate::toString).toList());
    }

    @Test
    void daysBeforeTheStartDateInTheFirstWeekAreSkipped() {
        // Empieza el miércoles 13: el lunes de esa semana ya pasó, así que la primera es el miércoles.
        var wednesday = interval("2027-01-13T11:00:00Z", "2027-01-13T12:00:00Z");
        var pattern = new RecurrencePattern(1, Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), 3, null);

        assertEquals(List.of("2027-01-13", "2027-01-18", "2027-01-20"),
                dates(pattern.occurrences(wednesday, MADRID)).stream().map(LocalDate::toString).toList());
    }

    @Test
    void firstOccurrenceIsTheFirstSelectedDayWhenTheStartDayIsNotSelected() {
        // Empieza el lunes pero solo se eligen miércoles: la serie empieza el miércoles.
        var pattern = new RecurrencePattern(1, Set.of(DayOfWeek.WEDNESDAY), 2, null);

        assertEquals(List.of("2027-01-13", "2027-01-20"),
                dates(pattern.occurrences(MONDAY, MADRID)).stream().map(LocalDate::toString).toList());
    }

    @Test
    void untilIsInclusive() {
        var pattern = new RecurrencePattern(1, Set.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY), null,
                LocalDate.parse("2027-01-21"));

        assertEquals(List.of("2027-01-11", "2027-01-14", "2027-01-18", "2027-01-21"),
                dates(pattern.occurrences(MONDAY, MADRID)).stream().map(LocalDate::toString).toList());
    }

    @Test
    void keepsLocalTimeAcrossDaylightSavingChange() {
        // 12:00 locales. El 28 de marzo de 2027 Madrid pasa de CET (UTC+1) a CEST (UTC+2).
        var friday = interval("2027-03-26T11:00:00Z", "2027-03-26T12:00:00Z");
        var pattern = new RecurrencePattern(1, Set.of(DayOfWeek.FRIDAY, DayOfWeek.MONDAY), 3, null);

        var result = pattern.occurrences(friday, MADRID);

        assertEquals(Instant.parse("2027-03-26T11:00:00Z"), result.get(0).start());
        assertEquals(Instant.parse("2027-03-29T10:00:00Z"), result.get(1).start());
        assertEquals(Instant.parse("2027-03-29T11:00:00Z"), result.get(1).end());
        assertEquals(Instant.parse("2027-04-02T10:00:00Z"), result.get(2).start());
    }

    @Test
    void rejectsSeriesOutsideTheAllowedSize() {
        for (int count : new int[]{0, 1, 53}) {
            var ex = assertThrows(RuleViolationException.class,
                    () -> RecurrencePattern.weekly(count).occurrences(MONDAY, MADRID));
            assertEquals("INVALID_RECURRENCE", ex.code());
        }
        var tooMany = new RecurrencePattern(1, Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), null, LocalDate.parse("2027-12-31"));
        assertEquals("INVALID_RECURRENCE", assertThrows(RuleViolationException.class,
                () -> tooMany.occurrences(MONDAY, MADRID)).code());
        var tooFew = new RecurrencePattern(1, Set.of(DayOfWeek.MONDAY), null, LocalDate.parse("2027-01-15"));
        assertEquals("INVALID_RECURRENCE", assertThrows(RuleViolationException.class,
                () -> tooFew.occurrences(MONDAY, MADRID)).code());
    }

    @Test
    void rejectsAnEndDateBeforeTheFirstBooking() {
        var pattern = new RecurrencePattern(1, Set.of(), null, LocalDate.parse("2027-01-01"));

        assertEquals("INVALID_RECURRENCE",
                assertThrows(RuleViolationException.class, () -> pattern.occurrences(MONDAY, MADRID)).code());
    }

    @Test
    void rejectsAnInvalidPattern() {
        // Ni número de repeticiones ni fecha final, o las dos a la vez
        assertThrows(RuleViolationException.class, () -> new RecurrencePattern(1, Set.of(), null, null));
        assertThrows(RuleViolationException.class,
                () -> new RecurrencePattern(1, Set.of(), 3, LocalDate.parse("2027-02-01")));
        // Intervalo fuera de rango
        assertThrows(RuleViolationException.class, () -> new RecurrencePattern(0, Set.of(), 3, null));
        assertThrows(RuleViolationException.class, () -> new RecurrencePattern(53, Set.of(), 3, null));
    }
}
