package com.spabila.domain.booking.service;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.shared.vo.TimeSlot;
import com.spabila.domain.space.model.Space;

import java.time.Instant;

/** Reglas de validez de una reserva que no dependen de otras reservas. */
public class BookingPolicy {

    public void validate(Space space, TimeInterval interval, Instant now) {
        validate(space, interval, now, false);
    }

    /**
     * Con {@code timeUnchanged} (se modifica una reserva sin mover su tramo) no se exige la rejilla de huecos
     * ni la duración mínima: las reservas hechas con una granularidad anterior se respetan.
     */
    public void validate(Space space, TimeInterval interval, Instant now, boolean timeUnchanged) {
        if (!space.active()) {
            throw new RuleViolationException("SPACE_INACTIVE", "El espacio no admite reservas");
        }
        if (!interval.start().isAfter(now)) {
            throw new RuleViolationException("START_IN_PAST", "La reserva debe empezar en el futuro");
        }
        if (timeUnchanged) {
            return;
        }
        if (!TimeSlot.isAligned(interval.start()) || !TimeSlot.isAligned(interval.end())) {
            throw new RuleViolationException("NOT_ALIGNED",
                    "El inicio y el fin deben ser múltiplos de " + TimeSlot.MINUTES + " minutos");
        }
        if (interval.duration().toMinutes() < space.minBookingMinutes()) {
            throw new RuleViolationException("TOO_SHORT",
                    "La duración mínima es de " + space.minBookingMinutes() + " minutos");
        }
    }

}
