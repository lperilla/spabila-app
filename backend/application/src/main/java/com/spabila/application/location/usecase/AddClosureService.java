package com.spabila.application.location.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.command.AddClosureCommand;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.port.in.AddClosureUseCase;
import com.spabila.domain.location.port.out.ClosurePort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.vo.TimeInterval;

import java.time.Clock;

public class AddClosureService implements AddClosureUseCase {

    private final LocationSchedulePort schedules;
    private final ClosurePort closures;
    private final BookingPort bookings;
    private final Clock clock;

    public AddClosureService(LocationSchedulePort schedules, ClosurePort closures,
                             BookingPort bookings, Clock clock) {
        this.schedules = schedules;
        this.closures = closures;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Closure execute(AddClosureCommand command) {
        var interval = new TimeInterval(command.start(), command.end());
        var now = clock.instant();
        if (!interval.end().isAfter(now)) {
            throw new IllegalArgumentException("El cierre debe terminar en el futuro");
        }
        var updated = schedules.load(command.locationId()).withClosure(interval);
        AffectsBookingsException.requireNone(updated.affectedIds(
                bookings.findFutureConfirmedByLocation(command.locationId(), now)));
        String reason = command.reason() == null || command.reason().isBlank() ? null : command.reason().trim();
        return closures.add(new Closure(null, command.locationId(), interval, reason));
    }
}
