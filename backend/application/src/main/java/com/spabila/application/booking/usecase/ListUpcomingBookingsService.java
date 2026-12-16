package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSummary;
import com.spabila.domain.booking.port.in.ListUpcomingBookingsUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ListUpcomingBookingsService implements ListUpcomingBookingsUseCase {

    private final BookingPort bookings;
    private final UserPort users;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final Clock clock;

    public ListUpcomingBookingsService(BookingPort bookings, UserPort users,
                                       SpacePort spaces, LocationPort locations, Clock clock) {
        this.bookings = bookings;
        this.users = users;
        this.spaces = spaces;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public List<BookingSummary> execute() {
        List<Booking> upcoming = bookings.findUpcoming(clock.instant());
        Set<Long> userIds = upcoming.stream().map(Booking::userId).collect(Collectors.toSet());
        Set<Long> spaceIds = upcoming.stream().map(Booking::spaceId).collect(Collectors.toSet());
        Map<Long, User> userById = users.findAllByIds(userIds).stream()
                .collect(Collectors.toMap(User::id, Function.identity()));
        Map<Long, Space> spaceById = spaces.findAllByIds(spaceIds).stream()
                .collect(Collectors.toMap(Space::id, Function.identity()));
        Map<Long, Location> locationById = locations.findAll().stream()
                .collect(Collectors.toMap(Location::id, Function.identity()));

        return upcoming.stream().map(b -> {
            User user = userById.get(b.userId());
            Space space = spaceById.get(b.spaceId());
            Location location = space == null ? null : locationById.get(space.locationId());
            return new BookingSummary(b.id(),
                    user == null ? "?" : user.email(),
                    user == null ? "?" : user.fullName(),
                    space == null ? "?" : space.name(),
                    location == null ? "?" : location.name(),
                    b.interval(), b.reason(), b.color(), b.emoji());
        }).toList();
    }
}
