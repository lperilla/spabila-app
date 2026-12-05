package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.CancelBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;

import java.util.List;

public interface CancelBookingSeriesUseCase {

    /** Devuelve las reservas canceladas por orden de inicio. */
    List<Booking> execute(CancelBookingSeriesCommand command);
}
