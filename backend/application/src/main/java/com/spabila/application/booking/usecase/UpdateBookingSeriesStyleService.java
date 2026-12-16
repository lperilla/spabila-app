package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.booking.command.UpdateBookingSeriesStyleCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.UpdateBookingSeriesStyleUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

public class UpdateBookingSeriesStyleService implements UpdateBookingSeriesStyleUseCase {

    private final UserPort users;
    private final BookingPort bookings;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public UpdateBookingSeriesStyleService(UserPort users, BookingPort bookings, Clock clock,
                                           UnitOfWorkPort unitOfWork, BookingNotifier notifier) {
        this.users = users;
        this.bookings = bookings;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public List<Booking> execute(UpdateBookingSeriesStyleCommand command) {
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking booking = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        booking.requireManagedBy(actor);
        if (!booking.recurring()) {
            throw new RuleViolationException("NOT_RECURRING", "La reserva no forma parte de una serie");
        }
        Instant now = clock.instant();
        Instant after = booking.interval().start();
        List<Booking> restyled = bookings.findConfirmedBySeries(booking.seriesId()).stream()
                .filter(b -> b.interval().start().isAfter(after) && b.interval().start().isAfter(now))
                .map(b -> b.restyle(command.reason(), command.color(), command.emoji(), now))
                .toList();
        if (restyled.isEmpty()) {
            return restyled;
        }
        return unitOfWork.execute(() -> {
            List<Booking> saved = bookings.updateAll(restyled);
            notifier.changed(saved, actor); // un solo aviso con una modificación por reserva
            return saved;
        });
    }
}
