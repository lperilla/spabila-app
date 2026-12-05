package com.spabila.application.booking.usecase;

import com.spabila.domain.booking.command.ListSpaceAgendaQuery;
import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.port.in.ListSpaceAgendaUseCase;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.shared.vo.TimeInterval;

import java.util.List;

public class ListSpaceAgendaService implements ListSpaceAgendaUseCase {

    private final BookingPort bookings;

    public ListSpaceAgendaService(BookingPort bookings) {
        this.bookings = bookings;
    }

    @Override
    public List<TimeInterval> execute(ListSpaceAgendaQuery query) {
        if (query.from() == null || query.to() == null || !query.to().isAfter(query.from())) {
            throw new IllegalArgumentException("Rango de fechas no válido");
        }
        return bookings.findConfirmedBySpaceBetween(query.spaceId(), query.from(), query.to()).stream()
                .map(Booking::interval).toList();
    }
}
