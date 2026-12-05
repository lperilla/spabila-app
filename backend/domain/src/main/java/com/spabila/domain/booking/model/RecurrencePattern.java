package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Patrón de una serie de reservas, al estilo del «Periódico» de Outlook: cada {@code intervalWeeks} semanas, en los
 * {@code daysOfWeek} indicados, a la misma hora local del lugar, hasta {@code occurrences} reservas en total o hasta
 * la fecha {@code until} (inclusive). Exactamente uno de los dos finales.
 *
 * <p>Sin días ({@code daysOfWeek} vacío) se usa el día de la semana de la primera reserva, que es la serie semanal
 * de siempre. La primera ocurrencia es el primer día elegido que no sea anterior a la fecha de inicio. Las semanas
 * van de lunes a domingo y se cuentan desde la de la fecha de inicio.
 */
public record RecurrencePattern(int intervalWeeks, Set<DayOfWeek> daysOfWeek, Integer occurrences, LocalDate until) {

    public static final int MIN_OCCURRENCES = 2;
    public static final int MAX_OCCURRENCES = 52;
    public static final int MAX_INTERVAL_WEEKS = 52;

    public RecurrencePattern {
        if (intervalWeeks < 1 || intervalWeeks > MAX_INTERVAL_WEEKS) {
            throw invalid("La repetición debe ser cada 1 a " + MAX_INTERVAL_WEEKS + " semanas");
        }
        if ((occurrences == null) == (until == null)) {
            throw invalid("Indica cuántas veces se repite o hasta qué fecha (solo una de las dos)");
        }
        daysOfWeek = daysOfWeek == null ? Set.of() : Set.copyOf(daysOfWeek);
    }

    /** Cada semana, el mismo día de la semana que la primera reserva, {@code occurrences} veces en total. */
    public static RecurrencePattern weekly(int occurrences) {
        return new RecurrencePattern(1, Set.of(), occurrences, null);
    }

    /** Las reservas de la serie, en orden, a partir de la primera. Rechaza series de menos de 2 o más de 52. */
    public List<TimeInterval> occurrences(TimeInterval first, ZoneId zone) {
        if (occurrences != null && (occurrences < MIN_OCCURRENCES || occurrences > MAX_OCCURRENCES)) {
            throw invalid("El número de repeticiones debe estar entre " + MIN_OCCURRENCES + " y " + MAX_OCCURRENCES);
        }
        ZonedDateTime start = first.start().atZone(zone);
        ZonedDateTime end = first.end().atZone(zone);
        LocalDate firstDate = start.toLocalDate();
        if (until != null && until.isBefore(firstDate)) {
            throw invalid("La fecha final no puede ser anterior a la primera reserva");
        }
        Set<DayOfWeek> days = daysOfWeek.isEmpty() ? Set.of(firstDate.getDayOfWeek()) : daysOfWeek;
        long daysSpanned = ChronoUnit.DAYS.between(firstDate, end.toLocalDate());
        LocalDate weekStart = firstDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        List<TimeInterval> result = new ArrayList<>();
        for (int week = 0; ; week += intervalWeeks) {
            LocalDate monday = weekStart.plusWeeks(week);
            for (DayOfWeek day : DayOfWeek.values()) {
                if (!days.contains(day)) {
                    continue;
                }
                LocalDate date = monday.plusDays(day.getValue() - 1L);
                if (date.isBefore(firstDate)) {
                    continue;
                }
                if (occurrences != null ? result.size() == occurrences : date.isAfter(until)) {
                    return finish(result);
                }
                if (result.size() == MAX_OCCURRENCES) {
                    throw invalid("La serie no puede tener más de " + MAX_OCCURRENCES + " reservas");
                }
                ZonedDateTime s = ZonedDateTime.of(date, start.toLocalTime(), zone);
                ZonedDateTime e = ZonedDateTime.of(date.plusDays(daysSpanned), end.toLocalTime(), zone);
                result.add(new TimeInterval(s.toInstant(), e.toInstant()));
            }
        }
    }

    private static List<TimeInterval> finish(List<TimeInterval> result) {
        if (result.size() < MIN_OCCURRENCES) {
            throw invalid("La serie debe tener al menos " + MIN_OCCURRENCES + " reservas");
        }
        return List.copyOf(result);
    }

    private static RuleViolationException invalid(String message) {
        return new RuleViolationException("INVALID_RECURRENCE", message);
    }
}
