package com.spabila.domain.availability.model;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Horario efectivo de un lugar: tramos semanales en hora local más cierres excepcionales (un intervalo concreto)
 * y cierres repetidos (una franja horaria que se repite cada semana). Un lugar sin tramos está cerrado siempre.
 */
public record LocationSchedule(ZoneId zone, List<OpeningSlot> slots, List<TimeInterval> closures,
                               List<RecurringClosure> recurringClosures) {

    public static final String OUTSIDE_HOURS = "OUTSIDE_OPENING_HOURS";
    public static final String CLOSED = "LOCATION_CLOSED";

    public LocationSchedule {
        slots = normalize(slots);
        closures = List.copyOf(closures);
        recurringClosures = List.copyOf(recurringClosures);
    }

    /** Horario sin cierres repetidos. */
    public LocationSchedule(ZoneId zone, List<OpeningSlot> slots, List<TimeInterval> closures) {
        this(zone, slots, closures, List.of());
    }

    /**
     * Ordena los tramos y fusiona los que se tocan (08-12 y 12-20 → 08-20).
     *
     * @throws RuleViolationException con código INVALID_HOURS si dos tramos del mismo día se solapan
     */
    public static List<OpeningSlot> normalize(List<OpeningSlot> input) {
        var sorted = new ArrayList<>(input);
        sorted.sort(Comparator.comparing(OpeningSlot::day).thenComparing(OpeningSlot::open));
        var result = new ArrayList<OpeningSlot>();
        for (OpeningSlot slot : sorted) {
            OpeningSlot last = result.isEmpty() ? null : result.get(result.size() - 1);
            if (last != null && last.day() == slot.day()) {
                if (slot.open().isBefore(last.close())) {
                    throw new RuleViolationException("INVALID_HOURS",
                            "Hay tramos solapados el mismo día (" + slot.day() + ")");
                }
                if (slot.open().equals(last.close())) {
                    result.set(result.size() - 1, new OpeningSlot(last.day(), last.open(), slot.close()));
                    continue;
                }
            }
            result.add(slot);
        }
        return List.copyOf(result);
    }

    public LocationSchedule withSlots(List<OpeningSlot> newSlots) {
        return new LocationSchedule(zone, newSlots, closures, recurringClosures);
    }

    public LocationSchedule withClosure(TimeInterval closure) {
        var all = new ArrayList<>(closures);
        all.add(closure);
        return new LocationSchedule(zone, slots, all, recurringClosures);
    }

    public LocationSchedule withRecurringClosure(RecurringClosure closure) {
        var all = new ArrayList<>(recurringClosures);
        all.add(closure);
        return new LocationSchedule(zone, slots, closures, all);
    }

    /** Código de la regla incumplida, o vacío si el intervalo es reservable según este horario. */
    public Optional<String> violation(TimeInterval interval) {
        ZonedDateTime start = interval.start().atZone(zone);
        ZonedDateTime end = interval.end().atZone(zone);
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return Optional.of(OUTSIDE_HOURS); // las reservas no cruzan la medianoche
        }
        DayOfWeek day = start.getDayOfWeek();
        LocalTime from = start.toLocalTime();
        LocalTime to = end.toLocalTime();
        boolean insideSlot = slots.stream().anyMatch(s ->
                s.day() == day && !from.isBefore(s.open()) && !to.isAfter(s.close()));
        if (!insideSlot) {
            return Optional.of(OUTSIDE_HOURS);
        }
        LocalDate date = start.toLocalDate();
        if (closures.stream().anyMatch(interval::overlaps)
                || recurringClosures.stream().anyMatch(c -> c.overlaps(date, from, to))) {
            return Optional.of(CLOSED);
        }
        return Optional.empty();
    }

    public void validate(TimeInterval interval) {
        violation(interval).ifPresent(code -> {
            throw new RuleViolationException(code, code.equals(CLOSED)
                    ? "El lugar está cerrado en ese horario"
                    : "La reserva debe estar dentro del horario de apertura del día");
        });
    }

    /** Ids de las reservas que dejarían de ser válidas con este horario. */
    public List<Long> affectedIds(List<Booking> bookings) {
        return bookings.stream()
                .filter(b -> violation(b.interval()).isPresent())
                .map(Booking::id)
                .toList();
    }
}
