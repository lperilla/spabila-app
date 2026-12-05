package com.spabila.domain.booking.service;

import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.shared.vo.TimeInterval;

import java.time.ZoneId;
import java.util.List;

/** Serie semanal simple (mismo día y hora, N veces). Es un caso particular de {@link RecurrencePattern}. */
public final class WeeklyRecurrence {

    public static final int MIN_OCCURRENCES = RecurrencePattern.MIN_OCCURRENCES;
    public static final int MAX_OCCURRENCES = RecurrencePattern.MAX_OCCURRENCES;

    private WeeklyRecurrence() {
    }

    public static List<TimeInterval> occurrences(TimeInterval first, ZoneId zone, int count) {
        return RecurrencePattern.weekly(count).occurrences(first, zone);
    }
}
