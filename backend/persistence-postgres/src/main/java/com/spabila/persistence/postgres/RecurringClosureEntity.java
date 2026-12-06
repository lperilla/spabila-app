package com.spabila.persistence.postgres;

import com.spabila.domain.location.model.RecurringClosure;
import jakarta.persistence.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.stream.Collectors;

@Entity
@Table(name = "location_recurring_closure")
class RecurringClosureEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "location_id", nullable = false)
    long locationId;

    /** Nombres de DayOfWeek separados por comas, p. ej. "SATURDAY,SUNDAY". */
    @Column(nullable = false)
    String days;

    @Column(name = "start_time", nullable = false)
    LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    LocalTime endTime;

    @Column(name = "valid_from")
    LocalDate validFrom;

    @Column(name = "valid_until")
    LocalDate validUntil;

    String reason;

    static RecurringClosureEntity fromDomain(RecurringClosure c) {
        var e = new RecurringClosureEntity();
        e.id = c.id();
        e.locationId = c.locationId();
        e.days = c.days().stream().sorted(Comparator.naturalOrder()).map(DayOfWeek::name)
                .collect(Collectors.joining(","));
        e.startTime = c.start();
        e.endTime = c.end();
        e.validFrom = c.validFrom();
        e.validUntil = c.validUntil();
        e.reason = c.reason();
        return e;
    }

    RecurringClosure toDomain() {
        var parsed = EnumSet.copyOf(Arrays.stream(days.split(",")).map(DayOfWeek::valueOf).toList());
        return new RecurringClosure(id, locationId, parsed, startTime, endTime, validFrom, validUntil, reason);
    }
}
