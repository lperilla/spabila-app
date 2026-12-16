package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingSearchCriteria;
import com.spabila.domain.booking.model.MyBooking;
import com.spabila.domain.booking.port.in.SearchMyBookingsUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class SearchMyBookingsService implements SearchMyBookingsUseCase {

    private final BookingPort bookings;
    private final SpacePort spaces;
    private final LocationPort locations;
    private final Clock clock;

    public SearchMyBookingsService(BookingPort bookings, SpacePort spaces, LocationPort locations, Clock clock) {
        this.bookings = bookings;
        this.spaces = spaces;
        this.locations = locations;
        this.clock = clock;
    }

    @Override
    public PageResult<MyBooking> execute(SearchMyBookingsQuery query) {
        BookingSearchCriteria criteria = query.criteria();
        if (query.locationId() != null) {
            Set<Long> inLocation = spaces.findAll().stream()
                    .filter(s -> s.locationId() == query.locationId())
                    .map(Space::id).collect(Collectors.toSet());
            Set<Long> wanted = new HashSet<>(criteria.spaceIds().isEmpty() ? inLocation : criteria.spaceIds());
            wanted.retainAll(inLocation);
            if (wanted.isEmpty()) {
                return new PageResult<>(List.of(), criteria.page(), criteria.size(), 0);
            }
            criteria = criteria.withSpaceIds(wanted);
        }

        PageResult<Booking> found = bookings.search(query.userId(), criteria, clock.instant());
        Map<Long, Space> spaceById = spaces.findAllByIds(
                found.items().stream().map(Booking::spaceId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Space::id, Function.identity()));
        Map<Long, Location> locationById = locations.findAll().stream()
                .collect(Collectors.toMap(Location::id, Function.identity()));

        return found.map(b -> {
            Space space = spaceById.get(b.spaceId());
            Location location = locationById.get(space.locationId());
            return new MyBooking(b.id(), space.id(), space.name(), location.id(), location.name(),
                    location.timezone(), b.interval(), b.reason(), b.recurring(), b.status(), b.color(), b.emoji());
        });
    }
}
