package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.ExtendBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.ExtendBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;

public class ExtendBookingService implements ExtendBookingUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final Clock clock;

    public ExtendBookingService(UserPort users, SpacePort spaces, LocationSchedulePort schedules,
                                BookingPort bookings, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.schedules = schedules;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Booking execute(ExtendBookingCommand command) {
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking booking = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        booking.requireManagedBy(actor);

        Booking extended = booking.extend(command.newEnd(), clock.instant());
        Space space = spaces.findById(booking.spaceId())
                .orElseThrow(() -> new NotFoundException("Space", booking.spaceId()));
        schedules.load(space.locationId()).validate(extended.interval());
        return bookings.update(extended);
    }
}
