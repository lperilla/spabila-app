package com.spabila.application.space.usecase;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.AffectsBookingsException;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.in.DeactivateSpaceUseCase;
import com.spabila.domain.space.port.out.SpacePort;

import java.time.Clock;

public class DeactivateSpaceService implements DeactivateSpaceUseCase {

    private final SpacePort spaces;
    private final BookingPort bookings;
    private final Clock clock;

    public DeactivateSpaceService(SpacePort spaces, BookingPort bookings, Clock clock) {
        this.spaces = spaces;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Space execute(long spaceId) {
        Space space = spaces.findById(spaceId).orElseThrow(() -> new NotFoundException("Space", spaceId));
        AffectsBookingsException.requireNone(bookings.findFutureConfirmedBySpace(spaceId, clock.instant())
                .stream().map(Booking::id).toList());
        return spaces.save(space.withActive(false));
    }
}
