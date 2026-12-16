package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.MyBooking;
import com.spabila.domain.booking.port.in.ListMyBookingsUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ListMyBookingsService implements ListMyBookingsUseCase {

    private final BookingPort bookings;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final Clock clock;

    public ListMyBookingsService(BookingPort bookings, SpacePort spaces, LocationPort locations, Clock clock) {
        this.bookings = bookings;
        this.spaces = spaces;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public List<MyBooking> execute(long userId) {
        List<Booking> mine = bookings.findConfirmedByUser(userId, clock.instant());
        Map<Long, Space> spaceById = spaces.findAllByIds(
                mine.stream().map(Booking::spaceId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Space::id, Function.identity()));
        Map<Long, Location> locationById = locations.findAll().stream()
                .collect(Collectors.toMap(Location::id, Function.identity()));

        return mine.stream().map(b -> {
            Space space = spaceById.get(b.spaceId());
            Location location = locationById.get(space.locationId());
            return new MyBooking(b.id(), space.id(), space.name(), location.id(), location.name(),
                    location.timezone(), b.interval(), b.reason(), b.recurring(), b.status(), b.color(), b.emoji());
        }).toList();
    }
}
