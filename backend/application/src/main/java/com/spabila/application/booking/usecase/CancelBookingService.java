package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.booking.command.CancelBookingCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.CancelBookingUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.List;

public class CancelBookingService implements CancelBookingUseCase {

    private final UserPort users;
    private final BookingPort bookings;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public CancelBookingService(UserPort users, BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                BookingNotifier notifier) {
        this.users = users;
        this.bookings = bookings;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public Booking execute(CancelBookingCommand command) {
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking booking = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        booking.requireManagedBy(actor);
        Booking cancelled = booking.cancel(clock.instant());
        return unitOfWork.execute(() -> {
            Booking saved = bookings.update(cancelled);
            notifier.cancelled(List.of(saved), actor);
            return saved;
        });
    }
}
