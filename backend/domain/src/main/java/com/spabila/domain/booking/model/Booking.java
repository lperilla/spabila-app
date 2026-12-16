package com.spabila.domain.booking.model;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.user.model.User;

import java.time.Duration;
import java.time.Instant;

/**
 * {@code id} es null hasta que se persiste. {@code seriesId} es null en una reserva suelta y es común a todas
 * las ocurrencias de una reserva recurrente. {@code color} (id de {@link BookingColor}) y {@code emoji} son
 * personalización opcional de esta reserva (null = sin personalizar): no pertenecen al usuario ni a la sala.
 */
public record Booking(Long id, long userId, long spaceId, TimeInterval interval,
                      BookingStatus status, String reason, String seriesId, String color, String emoji) {

    private static final long SLOT_SECONDS = 15 * 60;

    public Booking {
        color = BookingColor.normalize(color);
        emoji = BookingEmoji.normalize(emoji);
    }

    /** Reserva sin personalizar. */
    public Booking(Long id, long userId, long spaceId, TimeInterval interval, BookingStatus status, String reason,
                   String seriesId) {
        this(id, userId, spaceId, interval, status, reason, seriesId, null, null);
    }

    /** Reserva suelta (no pertenece a ninguna serie). */
    public Booking(Long id, long userId, long spaceId, TimeInterval interval, BookingStatus status, String reason) {
        this(id, userId, spaceId, interval, status, reason, null);
    }

    public static Booking newConfirmed(long userId, long spaceId, TimeInterval interval, String reason) {
        return newConfirmed(userId, spaceId, interval, reason, null, null);
    }

    public static Booking newConfirmed(long userId, long spaceId, TimeInterval interval, String reason,
                                       String color, String emoji) {
        return new Booking(null, userId, spaceId, interval, BookingStatus.CONFIRMED, reason, null, color, emoji);
    }

    /** Ocurrencia confirmada de una serie recurrente. */
    public static Booking newConfirmedInSeries(long userId, long spaceId, TimeInterval interval, String reason,
                                               String seriesId) {
        return newConfirmedInSeries(userId, spaceId, interval, reason, seriesId, null, null);
    }

    public static Booking newConfirmedInSeries(long userId, long spaceId, TimeInterval interval, String reason,
                                               String seriesId, String color, String emoji) {
        return new Booking(null, userId, spaceId, interval, BookingStatus.CONFIRMED, reason, seriesId, color, emoji);
    }

    public boolean recurring() {
        return seriesId != null;
    }

    /** Solo el dueño de la reserva o un administrador pueden modificarla. */
    public void requireManagedBy(User actor) {
        if (actor.id() == null || (actor.id() != userId && !actor.role().isAdmin())) {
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
        return new Booking(id, userId, spaceId, interval, BookingStatus.CANCELLED, reason, seriesId, color, emoji);
    }

    /**
     * Mueve una reserva que aún no ha empezado a otra sala, día u hora, o cambia su motivo. Conserva la serie.
     * La validez del nuevo tramo y su disponibilidad las comprueba quien la use.
     */
    public Booking reschedule(long newSpaceId, TimeInterval newInterval, String newReason, Instant now) {
        return reschedule(newSpaceId, newInterval, newReason, color, emoji, now);
    }

    /** Como {@link #reschedule(long, TimeInterval, String, Instant)}, y además fija el color y el emoji (null los quita). */
    public Booking reschedule(long newSpaceId, TimeInterval newInterval, String newReason, String newColor,
                              String newEmoji, Instant now) {
        requireConfirmed();
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("ALREADY_STARTED",
                    "La reserva ya ha empezado: solo se puede finalizar o ampliar");
        }
        return new Booking(id, userId, newSpaceId, newInterval, status, newReason, seriesId, newColor, newEmoji);
    }

    /**
     * Cambia solo el motivo, el color y el emoji (null los quita) de una reserva que aún no ha empezado; el tramo y la
     * sala no se tocan. Conserva la serie.
     */
    public Booking restyle(String newReason, String newColor, String newEmoji, Instant now) {
        requireConfirmed();
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("ALREADY_STARTED",
                    "La reserva ya ha empezado: solo se puede finalizar o ampliar");
        }
        return new Booking(id, userId, spaceId, interval, status, newReason, seriesId, newColor, newEmoji);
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
        return new Booking(id, userId, spaceId, newInterval, status, reason, seriesId, color, emoji);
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
