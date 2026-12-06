package com.spabila.application.location.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.command.AddRecurringClosureCommand;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.in.AddRecurringClosureUseCase;
import com.spabila.domain.location.port.out.RecurringClosurePort;
import com.spabila.domain.shared.error.AffectsBookingsException;

import java.time.Clock;
import java.time.LocalDate;

public class AddRecurringClosureService implements AddRecurringClosureUseCase {

    private final LocationSchedulePort schedules;
    private final RecurringClosurePort closures;
    private final BookingPort bookings;
    private final Clock clock;

    public AddRecurringClosureService(LocationSchedulePort schedules, RecurringClosurePort closures,
                                      BookingPort bookings, Clock clock) {
        this.schedules = schedules;
        this.closures = closures;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public RecurringClosure execute(AddRecurringClosureCommand command) {
        String reason = command.reason() == null || command.reason().isBlank() ? null : command.reason().trim();
        var closure = new RecurringClosure(null, command.locationId(), command.days(), command.start(),
                command.end(), command.validFrom(), command.validUntil(), reason);
        var schedule = schedules.load(command.locationId());
        var now = clock.instant();
        LocalDate today = now.atZone(schedule.zone()).toLocalDate();
        if (closure.endedBefore(today)) {
            throw new IllegalArgumentException("El cierre debe aplicarse alguna fecha futura");
        }
        AffectsBookingsException.requireNone(schedule.withRecurringClosure(closure).affectedIds(
                bookings.findFutureConfirmedByLocation(command.locationId(), now)));
        return closures.add(closure);
    }
}
