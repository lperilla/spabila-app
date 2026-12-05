package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;

import java.time.Duration;
import java.time.Instant;

/**
 * {@code id} es null hasta que se persiste. {@code seriesId} es null en una reserva suelta y es común a todas
 * las ocurrencias de una reserva recurrente.
 */
public record Booking(Long id, long userId, long spaceId, TimeInterval interval,
                      BookingStatus status, String reason, String seriesId) {

    private static final long SLOT_SECONDS = 15 * 60;

    /** Reserva suelta (no pertenece a ninguna serie). */
    public Booking(Long id, long userId, long spaceId, TimeInterval interval, BookingStatus status, String reason) {
        this(id, userId, spaceId, interval, status, reason, null);
    }

    public static Booking newConfirmed(long userId, long spaceId, TimeInterval interval, String reason) {
        return new Booking(null, userId, spaceId, interval, BookingStatus.CONFIRMED, reason, null);
    }

    /** Ocurrencia confirmada de una serie recurrente. */
    public static Booking newConfirmedInSeries(long userId, long spaceId, TimeInterval interval, String reason,
                                               String seriesId) {
        return new Booking(null, userId, spaceId, interval, BookingStatus.CONFIRMED, reason, seriesId);
    }

    public boolean recurring() {
        return seriesId != null;
    }

    /** Solo el dueño de la reserva o un administrador pueden modificarla. */
    public void requireManagedBy(User actor) {
        if (actor.id() == null || (actor.id() != userId && actor.role() != Role.ADMIN)) {
            throw new RuleViolationException("NOT_OWNER", "Esta reserva no es tuya");
        }
    }

    /** Cancela una reserva que aún no ha empezado. Una en curso se finaliza, no se cancela. */
    public Booking cancel(Instant now) {
        requireConfirmed();
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("ALREADY_STARTED",
                    "La reserva ya ha empezado: finalízala en lugar de cancelarla");
        }
        return new Booking(id, userId, spaceId, interval, BookingStatus.CANCELLED, reason, seriesId);
    }

    /**
     * Mueve una reserva que aún no ha empezado a otra sala, día u hora, o cambia su motivo. Conserva la serie.
     * La validez del nuevo tramo y su disponibilidad las comprueba quien la use.
     */
    public Booking reschedule(long newSpaceId, TimeInterval newInterval, String newReason, Instant now) {
        requireConfirmed();
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("ALREADY_STARTED",
                    "La reserva ya ha empezado: solo se puede finalizar o ampliar");
        }
        return new Booking(id, userId, newSpaceId, newInterval, status, newReason, seriesId);
    }

    /** Acorta una reserva en curso: termina en el siguiente múltiplo de 15 minutos desde ahora. */
    public Booking finish(Instant now) {
        requireInProgress(now);
        Instant end = roundUp(now);
        if (!end.isAfter(interval.start())) {
            end = interval.start().plus(Duration.ofSeconds(SLOT_SECONDS));
        }
        if (!end.isBefore(interval.end())) {
            throw new RuleViolationException("ALREADY_ENDING", "La reserva termina en menos de 15 minutos");
        }
        return withInterval(new TimeInterval(interval.start(), end));
    }

    /** Alarga una reserva en curso. El solapamiento y el horario los comprueba quien la use. */
    public Booking extend(Instant newEnd, Instant now) {
        requireInProgress(now);
        if (newEnd == null || !newEnd.isAfter(interval.end())) {
            throw new RuleViolationException("NOT_LATER", "El nuevo fin debe ser posterior al actual");
        }
        if (newEnd.getEpochSecond() % SLOT_SECONDS != 0 || newEnd.getNano() != 0) {
            throw new RuleViolationException("NOT_ALIGNED", "El fin debe ser múltiplo de 15 minutos");
        }
        return withInterval(new TimeInterval(interval.start(), newEnd));
    }

    private Booking withInterval(TimeInterval newInterval) {
        return new Booking(id, userId, spaceId, newInterval, status, reason, seriesId);
    }

    private void requireConfirmed() {
        if (status != BookingStatus.CONFIRMED) {
            throw new RuleViolationException("NOT_CONFIRMED", "La reserva ya está cancelada");
        }
    }

    private void requireInProgress(Instant now) {
        requireConfirmed();
        if (interval.start().isAfter(now) || !interval.end().isAfter(now)) {
            throw new RuleViolationException("NOT_IN_PROGRESS", "La reserva no está en curso");
        }
    }

    private static Instant roundUp(Instant instant) {
        long seconds = instant.getEpochSecond() + (instant.getNano() > 0 ? 1 : 0);
        long rounded = (seconds + SLOT_SECONDS - 1) / SLOT_SECONDS * SLOT_SECONDS;
        return Instant.ofEpochSecond(rounded);
    }
}
