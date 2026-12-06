package com.spabila.domain.location.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Cierre que se repite cada semana en una franja horaria (hora de comida, descanso de fin de semana…): todo el
 * lugar cierra de {@code start} a {@code end}, en hora local, los días de la semana indicados. {@code validFrom} y
 * {@code validUntil} (ambos incluidos, opcionales) limitan las fechas en que se aplica. La franja no cruza la medianoche.
 */
public record RecurringClosure(Long id, long locationId, Set<DayOfWeek> days, LocalTime start, LocalTime end,
                               LocalDate validFrom, LocalDate validUntil, String reason) {

    public RecurringClosure {
        if (days == null || days.isEmpty()) {
            throw new IllegalArgumentException("Elige al menos un día de la semana");
        }
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la de inicio");
        }
        if (validFrom != null && validUntil != null && validUntil.isBefore(validFrom)) {
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial");
        }
        days = Collections.unmodifiableSet(EnumSet.copyOf(days));
    }

    /** ¿Se aplica en esa fecha local (día de la semana y rango de fechas)? */
    public boolean appliesOn(LocalDate date) {
        return days.contains(date.getDayOfWeek())
                && (validFrom == null || !date.isBefore(validFrom))
                && (validUntil == null || !date.isAfter(validUntil));
    }

    /** ¿La franja [from, to) de ese día local se solapa con el cierre? Solo cuenta si el cierre se aplica ese día. */
    public boolean overlaps(LocalDate date, LocalTime from, LocalTime to) {
        return appliesOn(date) && from.isBefore(end) && to.isAfter(start);
    }

    /** Ya no puede afectar a ninguna fecha a partir de {@code today}. */
    public boolean endedBefore(LocalDate today) {
        return validUntil != null && validUntil.isBefore(today);
    }
}
