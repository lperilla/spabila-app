package com.spabila.application.location.usecase;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.in.DeactivateLocationUseCase;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.error.NotFoundException;

import java.time.Clock;

public class DeactivateLocationService implements DeactivateLocationUseCase {

    private final LocationPort locations;
    private final BookingPort bookings;
    private final Clock clock;

    public DeactivateLocationService(LocationPort locations, BookingPort bookings, Clock clock) {
        this.locations = locations;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Location execute(long locationId) {
        Location location = locations.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location", locationId));
        AffectsBookingsException.requireNone(bookings.findFutureConfirmedByLocation(locationId, clock.instant())
                .stream().map(Booking::id).toList());
        return locations.save(location.withActive(false));
    }
}
