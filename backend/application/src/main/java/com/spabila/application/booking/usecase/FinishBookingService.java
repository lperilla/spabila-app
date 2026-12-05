package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.FinishBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.FinishBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;

public class FinishBookingService implements FinishBookingUseCase {

    private final UserPort users;
    private final BookingPort bookings;
    private final Clock clock;

    public FinishBookingService(UserPort users, BookingPort bookings, Clock clock) {
        this.users = users;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Override
    public Booking execute(FinishBookingCommand command) {
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking booking = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        booking.requireManagedBy(actor);
        return bookings.update(booking.finish(clock.instant()));
    }
}
