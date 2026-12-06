package com.spabila.domain.availability.model;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LocationScheduleTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    // 2027-01-11 es lunes; en enero Madrid está en UTC+1.
    private static final OpeningSlot MONDAY_MORNING = slot(DayOfWeek.MONDAY, "09:00", "13:00");
    private static final OpeningSlot MONDAY_EVENING = slot(DayOfWeek.MONDAY, "16:00", "20:00");

    private static OpeningSlot slot(DayOfWeek day, String open, String close) {
        return new OpeningSlot(day, LocalTime.parse(open), LocalTime.parse(close));
    }

    private static TimeInterval utc(String start, String end) {
        return new TimeInterval(Instant.parse(start), Instant.parse(end));
    }

    private LocationSchedule schedule(List<OpeningSlot> slots, List<TimeInterval> closures) {
        return new LocationSchedule(MADRID, slots, closures);
    }

    @Test
    void aRecurringClosureBlocksOnlyItsDaysAndHoursInLocalTime() {
        var slots = List.of(MONDAY_MORNING, slot(DayOfWeek.SATURDAY, "09:00", "20:00"));
        var lunch = new com.spabila.domain.location.model.RecurringClosure(null, 1L,
                java.util.Set.of(DayOfWeek.SATURDAY), LocalTime.of(13, 30), LocalTime.of(15, 30), null, null, null);
        var s = schedule(slots, List.of()).withRecurringClosure(lunch);

        // 2027-01-09 es sábado; Madrid UTC+1: 13:00-14:00 UTC = 14:00-15:00 local (dentro del cierre).
        assertEquals(Optional.of(LocationSchedule.CLOSED), s.violation(utc("2027-01-09T13:00:00Z", "2027-01-09T14:00:00Z")));
        // 10:00-11:00 UTC = 11:00-12:00 local: fuera de la franja.
        assertTrue(s.violation(utc("2027-01-09T10:00:00Z", "2027-01-09T11:00:00Z")).isEmpty());
        // Termina justo cuando empieza el cierre (12:30 UTC = 13:30 local).
        assertTrue(s.violation(utc("2027-01-09T11:30:00Z", "2027-01-09T12:30:00Z")).isEmpty());
        // El lunes no se aplica.
        assertTrue(s.violation(utc("2027-01-11T08:00:00Z", "2027-01-11T09:00:00Z")).isEmpty());
    }

    @Test
    void allowsBookingInsideSlotUsingLocalTime() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        // 10:00-11:00 UTC = 11:00-12:00 en Madrid
        assertEquals(Optional.empty(), s.violation(utc("2027-01-11T10:00:00Z", "2027-01-11T11:00:00Z")));
    }

    @Test
    void allowsBookingTouchingSlotBoundaries() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        // 08:00-12:00 UTC = 09:00-13:00 en Madrid
        assertTrue(s.violation(utc("2027-01-11T08:00:00Z", "2027-01-11T12:00:00Z")).isEmpty());
    }

    @Test
    void rejectsBookingOutsideHours() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        // 12:00-13:00 UTC = 13:00-14:00 en Madrid, ya cerrado
        assertEquals(Optional.of(LocationSchedule.OUTSIDE_HOURS),
                s.violation(utc("2027-01-11T12:00:00Z", "2027-01-11T13:00:00Z")));
    }

    @Test
    void rejectsBookingOnDayWithoutSlots() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        assertEquals(Optional.of(LocationSchedule.OUTSIDE_HOURS),
                s.violation(utc("2027-01-12T10:00:00Z", "2027-01-12T11:00:00Z")));
    }

    @Test
    void locationWithoutSlotsIsAlwaysClosed() {
        assertTrue(schedule(List.of(), List.of())
                .violation(utc("2027-01-11T10:00:00Z", "2027-01-11T11:00:00Z")).isPresent());
    }

    @Test
    void rejectsBookingSpanningTwoSeparateSlots() {
        var s = schedule(List.of(MONDAY_MORNING, MONDAY_EVENING), List.of());
        // 11:00-17:00 en Madrid atraviesa el descanso
        assertTrue(s.violation(utc("2027-01-11T10:00:00Z", "2027-01-11T16:00:00Z")).isPresent());
    }

    @Test
    void rejectsBookingCrossingMidnight() {
        var s = schedule(List.of(slot(DayOfWeek.MONDAY, "00:00", "23:59"), slot(DayOfWeek.TUESDAY, "00:00", "23:59")),
                List.of());
        assertTrue(s.violation(utc("2027-01-11T22:30:00Z", "2027-01-11T23:30:00Z")).isPresent());
    }

    @Test
    void rejectsBookingOverlappingClosure() {
        var closure = utc("2027-01-11T10:30:00Z", "2027-01-11T11:30:00Z");
        var s = schedule(List.of(MONDAY_MORNING), List.of(closure));
        assertEquals(Optional.of(LocationSchedule.CLOSED),
                s.violation(utc("2027-01-11T10:00:00Z", "2027-01-11T11:00:00Z")));
        // consecutivo al cierre: permitido
        assertTrue(s.violation(utc("2027-01-11T11:30:00Z", "2027-01-11T12:00:00Z")).isEmpty());
    }

    @Test
    void mergesTouchingSlotsSoBookingCanSpanThem() {
        var s = schedule(List.of(slot(DayOfWeek.MONDAY, "08:00", "12:00"), slot(DayOfWeek.MONDAY, "12:00", "20:00")),
                List.of());
        assertEquals(1, s.slots().size());
        assertTrue(s.violation(utc("2027-01-11T10:00:00Z", "2027-01-11T14:00:00Z")).isEmpty());
    }

    @Test
    void rejectsOverlappingSlotsSameDay() {
        var ex = assertThrows(RuleViolationException.class, () -> schedule(
                List.of(slot(DayOfWeek.MONDAY, "08:00", "12:00"), slot(DayOfWeek.MONDAY, "11:00", "14:00")),
                List.of()));
        assertEquals("INVALID_HOURS", ex.code());
    }

    @Test
    void affectedIdsListsOnlyBookingsThatBecomeInvalid() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        var inside = new Booking(1L, 1, 1, utc("2027-01-11T10:00:00Z", "2027-01-11T11:00:00Z"), null, null);
        var outside = new Booking(2L, 1, 1, utc("2027-01-11T14:00:00Z", "2027-01-11T15:00:00Z"), null, null);
        assertEquals(List.of(2L), s.affectedIds(List.of(inside, outside)));
    }

    @Test
    void validateThrowsWithCode() {
        var s = schedule(List.of(MONDAY_MORNING), List.of());
        var ex = assertThrows(RuleViolationException.class,
                () -> s.validate(utc("2027-01-11T14:00:00Z", "2027-01-11T15:00:00Z")));
        assertEquals(LocationSchedule.OUTSIDE_HOURS, ex.code());
    }
}
