package com.spabila.application.location.usecase;

import com.spabila.domain.availability.model.LocationSchedule;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.command.ReplaceOpeningHoursCommand;
import com.spabila.domain.location.model.OpeningSlot;
import com.spabila.domain.location.port.in.ReplaceOpeningHoursUseCase;
import com.spabila.domain.location.port.out.OpeningHoursPort;
import com.spabila.domain.shared.error.AffectsBookingsException;

import java.time.Clock;
import java.util.List;

public class ReplaceOpeningHoursService implements ReplaceOpeningHoursUseCase {

    private final LocationSchedulePort schedules;
    private final OpeningHoursPort hours;
    private final BookingPort bookings;
    private final Clock clock;

    public ReplaceOpeningHoursService(LocationSchedulePort schedules, OpeningHoursPort hours,
                                      BookingPort bookings, Clock clock) {
        this.schedules = schedules;
        this.hours = hours;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public List<OpeningSlot> execute(ReplaceOpeningHoursCommand command) {
        LocationSchedule updated = schedules.load(command.locationId()).withSlots(command.slots());
        AffectsBookingsException.requireNone(updated.affectedIds(
                bookings.findFutureConfirmedByLocation(command.locationId(), clock.instant())));
        hours.replace(command.locationId(), updated.slots());
        return updated.slots();
    }
}
