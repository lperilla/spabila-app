package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.MyBookingSpace;
import com.spabila.domain.booking.port.in.ListMyBookingSpacesUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.space.port.out.SpacePort;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ListMyBookingSpacesService implements ListMyBookingSpacesUseCase {

    private final BookingPort bookings;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final Clock clock;

    public ListMyBookingSpacesService(BookingPort bookings, SpacePort spaces, LocationPort locations, Clock clock) {
        this.bookings = bookings;
        this.spaces = spaces;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public List<MyBookingSpace> execute(SearchMyBookingsQuery query) {
        // Siempre solo las reservas del propio usuario: las salas salen de ellas y de nadie más.
        var ids = bookings.findSpaceIds(query.userId(), query.criteria(), clock.instant());
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Location> locationById = locations.findAll().stream()
                .collect(Collectors.toMap(Location::id, Function.identity()));
        return spaces.findAllByIds(ids).stream()
                .map(s -> new MyBookingSpace(s.id(), s.name(), s.locationId(), locationById.get(s.locationId()).name()))
                .sorted(Comparator.comparing(MyBookingSpace::locationName).thenComparing(MyBookingSpace::spaceName)
                        .thenComparing(MyBookingSpace::spaceId))
                .toList();
    }
}
