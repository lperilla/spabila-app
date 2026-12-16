package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.availability.port.out.LocationSchedulePort;
import com.spabila.domain.booking.command.CreateBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.CreateBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.booking.service.BookingPolicy;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.List;

public class CreateBookingService implements CreateBookingUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final LocationSchedulePort schedules;
    private final BookingPort bookings;
    private final BookingPolicy policy;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public CreateBookingService(UserPort users, SpacePort spaces, LocationPort locations,
                                LocationSchedulePort schedules, BookingPort bookings,
                                BookingPolicy policy, Clock clock, UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.schedules = schedules;
        this.bookings = bookings;
        this.policy = policy;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public Booking execute(CreateBookingCommand command) {
        User user = users.findById(command.userId())
                .orElseThrow(() -> new NotFoundException("User", command.userId()));
        if (!user.isActive()) {
            throw new RuleViolationException("USER_NOT_ACTIVE", "Tu cuenta no puede crear reservas");
        }
        Space space = spaces.findById(command.spaceId())
                .orElseThrow(() -> new NotFoundException("Space", command.spaceId()));
        Location location = locations.findById(space.locationId())
                .orElseThrow(() -> new NotFoundException("Location", space.locationId()));
        if (!location.active()) {
            throw new RuleViolationException("LOCATION_INACTIVE", "El lugar no admite reservas");
        }

        var interval = new TimeInterval(command.start(), command.end());
        policy.validate(space, interval, clock.instant());
        schedules.load(location.id()).validate(interval);

        return unitOfWork.execute(() -> {
            Booking created = bookings.createIfAvailable(
                    Booking.newConfirmed(user.id(), space.id(), interval, command.reason(), command.color(), command.emoji()));
            notifier.created(user, List.of(created));
            return created;
        });
    }
}
