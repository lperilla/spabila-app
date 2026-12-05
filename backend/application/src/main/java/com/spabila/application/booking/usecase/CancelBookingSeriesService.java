package com.spabila.application.booking.usecase;

import com.spabila.application.notification.BookingNotifier;
import com.spabila.domain.booking.command.CancelBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.CancelBookingSeriesUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

public class CancelBookingSeriesService implements CancelBookingSeriesUseCase {

    private final UserPort users;
    private final BookingPort bookings;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final BookingNotifier notifier;

    public CancelBookingSeriesService(UserPort users, BookingPort bookings, Clock clock, UnitOfWorkPort unitOfWork,
                                      BookingNotifier notifier) {
        this.users = users;
        this.bookings = bookings;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public List<Booking> execute(CancelBookingSeriesCommand command) {
        User actor = users.findById(command.actorId())
                .orElseThrow(() -> new NotFoundException("User", command.actorId()));
        Booking booking = bookings.findById(command.bookingId())
                .orElseThrow(() -> new NotFoundException("Booking", command.bookingId()));
        booking.requireManagedBy(actor);
        if (!booking.recurring()) {
            throw new RuleViolationException("NOT_RECURRING", "La reserva no forma parte de una serie");
        }
        Instant now = clock.instant();
        Instant from = booking.interval().start();
        List<Booking> cancelled = bookings.findConfirmedBySeries(booking.seriesId()).stream()
                .filter(b -> !b.interval().start().isBefore(from))
                .map(b -> b.cancel(now))
                .toList();
        return unitOfWork.execute(() -> {
            List<Booking> saved = bookings.updateAll(cancelled);
            if (!saved.isEmpty()) {
                notifier.cancelled(saved, actor); // un solo aviso con una cancelación por reserva
            }
            return saved;
        });
    }
}
