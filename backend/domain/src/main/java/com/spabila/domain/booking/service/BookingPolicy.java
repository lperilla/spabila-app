package com.spabila.domain.booking.service;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;

import java.time.Instant;

/** Reglas de validez de una reserva que no dependen de otras reservas. */
public class BookingPolicy {

    private static final long SLOT_SECONDS = 15 * 60;

    public void validate(Space space, TimeInterval interval, Instant now) {
        if (!space.active()) {
            throw new RuleViolationException("SPACE_INACTIVE", "El espacio no admite reservas");
        }
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("START_IN_PAST", "La reserva debe empezar en el futuro");
        }
        if (!isAligned(interval.start()) || !isAligned(interval.end())) {
            throw new RuleViolationException("NOT_ALIGNED", "El inicio y el fin deben ser múltiplos de 15 minutos");
        }
        if (interval.duration().toMinutes() < space.minBookingMinutes()) {
            throw new RuleViolationException("TOO_SHORT",
                    "La duración mínima es de " + space.minBookingMinutes() + " minutos");
        }
    }

    // Los desfases horarios reales son múltiplos de 15 min, así que alinear en UTC equivale a alinear en local.
    private static boolean isAligned(Instant instant) {
        return instant.getEpochSecond() % SLOT_SECONDS == 0 && instant.getNano() == 0;
    }
}
