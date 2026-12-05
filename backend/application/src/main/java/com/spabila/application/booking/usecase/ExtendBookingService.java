package com.spabila.application.booking.usecase;

import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.booking.command.ExtendBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.ExtendBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.List;

public class ExtendBookingService implements ExtendBookingUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public ExtendBookingService(UserPort users, SpacePort spaces, LocationSchedulePort schedules,
                                BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                BookingNotifier notifier) {
        this.users = users;
        this.spaces = spaces;
        this.schedules = schedules;
        this.bookings = bookings;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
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
        return unitOfWork.execute(() -> {
            Booking saved = bookings.update(extended);
            notifier.changed(List.of(saved), actor);
            return saved;
        });
    }
}
