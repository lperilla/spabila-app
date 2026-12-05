package com.spabila.domain.booking.model;

import java.time.Instant;

/** Qué reservas propias se buscan según su estado y su momento. */
public enum BookingStatusFilter {
    /** Confirmadas que aún no han terminado (incluye las en curso). */
    UPCOMING,
    /** Confirmadas que ya han terminado. */
    PAST,
    CANCELLED,
    ALL;

    /** ¿Cumple la reserva este filtro en el instante {@code now}? */
    public boolean matches(Booking booking, Instant now) {
        boolean confirmed = booking.status() == BookingStatus.CONFIRMED;
        boolean ended = !booking.interval().end().isAfter(now);
        return switch (this) {
            case UPCOMING -> confirmed && !ended;
            case PAST -> confirmed && ended;
            case CANCELLED -> !confirmed;
            case ALL -> true;
        };
    }
}
