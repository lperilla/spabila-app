package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.ListCalendarQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.CalendarEntry;
import com.spabila.domain.booking.port.in.ListCalendarUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ListCalendarService implements ListCalendarUseCase {

    /** Un calendario muestra una semana o un mes como mucho; así no se pide el histórico entero de golpe. */
    private static final Duration MAX_RANGE = Duration.ofDays(35);

    private final BookingPort bookings;
    private final UserPort users;

    public ListCalendarService(BookingPort bookings, UserPort users) {
        this.bookings = bookings;
        this.users = users;
    }

    @Override
    public List<CalendarEntry> execute(ListCalendarQuery query) {
        if (query.from() == null || query.to() == null || !query.to().isAfter(query.from())
                || Duration.between(query.from(), query.to()).compareTo(MAX_RANGE) > 0) {
            throw new IllegalArgumentException("Rango de fechas no válido (máximo 35 días)");
        }
        User viewer = users.findById(query.viewerId())
                .orElseThrow(() -> new NotFoundException("User", query.viewerId()));

        List<Booking> found = query.spaceId() != null
                ? bookings.findConfirmedBySpaceBetween(query.spaceId(), query.from(), query.to())
                : bookings.findConfirmedByLocationBetween(query.locationId(), query.from(), query.to());

        Map<Long, User> bookers = users.findAllByIds(found.stream().map(Booking::userId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(User::id, Function.identity()));

        return found.stream().map(b -> {
            boolean manageable = b.userId() == viewer.id() || viewer.role() == Role.ADMIN;
            User booker = bookers.get(b.userId());
            return new CalendarEntry(manageable ? b.id() : null, b.spaceId(), b.interval(), manageable,
                    booker == null ? "?" : booker.fullName(), manageable ? b.reason() : null, manageable && b.recurring());
        }).toList();
    }
}
