package com.spabila.domain.shared.vo;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class TimeIntervalTest {

    private TimeInterval of(String start, String end) {
        return new TimeInterval(Instant.parse(start), Instant.parse(end));
    }

    @Test
    void consecutiveIntervalsDoNotOverlap() {
        var a = of("2027-01-10T10:00:00Z", "2027-01-10T11:00:00Z");
        var b = of("2027-01-10T11:00:00Z", "2027-01-10T12:00:00Z");
        assertFalse(a.overlaps(b));
        assertFalse(b.overlaps(a));
    }

    @Test
    void partialAndContainedIntervalsOverlap() {
        var a = of("2027-01-10T10:00:00Z", "2027-01-10T12:00:00Z");
        assertTrue(a.overlaps(of("2027-01-10T11:00:00Z", "2027-01-10T13:00:00Z")));
        assertTrue(a.overlaps(of("2027-01-10T10:30:00Z", "2027-01-10T11:00:00Z")));
    }

    @Test
    void rejectsEmptyOrInvertedInterval() {
        assertThrows(IllegalArgumentException.class,
                () -> of("2027-01-10T10:00:00Z", "2027-01-10T10:00:00Z"));
        assertThrows(IllegalArgumentException.class,
                () -> of("2027-01-10T11:00:00Z", "2027-01-10T10:00:00Z"));
    }
}
