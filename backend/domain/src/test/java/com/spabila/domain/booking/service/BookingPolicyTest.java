package com.spabila.domain.booking.service;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class BookingPolicyTest {

    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private final BookingPolicy policy = new BookingPolicy();

    private Space space(boolean active, int minMinutes) {
        return new Space(1L, 1, "Sala", null, 10, active, minMinutes);
    }

    private TimeInterval interval(String start, String end) {
        return new TimeInterval(Instant.parse(start), Instant.parse(end));
    }

    private String codeOf(Space space, TimeInterval interval) {
        return assertThrows(RuleViolationException.class, () -> policy.validate(space, interval, NOW)).code();
    }

    @Test
    void acceptsValidFutureAlignedBooking() {
        assertDoesNotThrow(() -> policy.validate(space(true, 30),
                interval("2027-01-10T11:00:00Z", "2027-01-10T11:30:00Z"), NOW));
    }

    @Test
    void rejectsInactiveSpace() {
        assertEquals("SPACE_INACTIVE", codeOf(space(false, 30),
                interval("2027-01-10T11:00:00Z", "2027-01-10T12:00:00Z")));
    }

    @Test
    void rejectsStartInPastOrNow() {
        assertEquals("START_IN_PAST", codeOf(space(true, 30),
                interval("2027-01-10T10:00:00Z", "2027-01-10T11:00:00Z")));
    }

    @Test
    void rejectsNotAlignedTimes() {
        assertEquals("NOT_ALIGNED", codeOf(space(true, 30),
                interval("2027-01-10T11:05:00Z", "2027-01-10T12:00:00Z")));
    }

    @Test
    void rejectsShorterThanSpaceMinimum() {
        assertEquals("TOO_SHORT", codeOf(space(true, 60),
                interval("2027-01-10T11:00:00Z", "2027-01-10T11:30:00Z")));
    }

    @Test
    void rejectsQuarterHoursNowThatTheGridIsThirtyMinutes() {
        assertEquals("NOT_ALIGNED", codeOf(space(true, 30),
                interval("2027-01-10T11:15:00Z", "2027-01-10T12:00:00Z")));
    }

    @Test
    void anUnchangedIntervalKeepsItsOldGridAndShortness() {
        assertDoesNotThrow(() -> policy.validate(space(true, 60),
                interval("2027-01-10T11:15:00Z", "2027-01-10T11:30:00Z"), NOW, true));
    }

    @Test
    void anUnchangedIntervalStillMustBeInTheFutureAndInAnActiveSpace() {
        var past = interval("2027-01-10T09:15:00Z", "2027-01-10T09:30:00Z");
        assertEquals("START_IN_PAST", assertThrows(RuleViolationException.class,
                () -> policy.validate(space(true, 30), past, NOW, true)).code());
        var later = interval("2027-01-10T11:15:00Z", "2027-01-10T11:30:00Z");
        assertEquals("SPACE_INACTIVE", assertThrows(RuleViolationException.class,
                () -> policy.validate(space(false, 30), later, NOW, true)).code());
    }
}
