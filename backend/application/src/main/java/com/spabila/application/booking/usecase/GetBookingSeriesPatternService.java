package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.GetBookingSeriesPatternQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.RecurrencePattern;
import com.spabila.domain.booking.port.in.GetBookingSeriesPatternUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class GetBookingSeriesPatternService implements GetBookingSeriesPatternUseCase {

    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final BookingPort bookings;
    private final Clock clock;

    public GetBookingSeriesPatternService(UserPort users, SpacePort spaces, LocationPort locations,
                                          BookingPort bookings, Clock clock) {
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Optional<RecurrencePattern> execute(GetBookingSeriesPatternQuery query) {
        User actor = users.findById(query.actorId())
                .orElseThrow(() -> new NotFoundException("User", query.actorId()));
        Booking booking = bookings.findById(query.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", query.bookingId()));
        booking.requireManagedBy(actor);
        if (!booking.recurring()) {
            return Optional.empty();
        }
        var zone = locations.findById(spaces.findById(booking.spaceId())
                        .orElseThrow(() -> new NotFoundException("Space", booking.spaceId())).locationId())
                .orElseThrow(() -> new NotFoundException("Location", booking.spaceId())).timezone();
        Instant now = clock.instant();
        Instant from = booking.interval().start();
        List<TimeInterval> following = bookings.findConfirmedBySeries(booking.seriesId()).stream()
                .filter(b -> !b.interval().start().isBefore(from) && b.interval().start().isAfter(now))
                .map(Booking::interval).toList();
        return RecurrencePattern.infer(following, zone);
    }
}
