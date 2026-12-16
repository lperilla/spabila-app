package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.UpdateBookingSeriesStyleCommand;
import com.spabila.domain.booking.model.Booking;

import java.util.List;

public interface UpdateBookingSeriesStyleUseCase {

    /** Devuelve las reservas modificadas (las siguientes que aún no han empezado) por orden de inicio. */
    List<Booking> execute(UpdateBookingSeriesStyleCommand command);
}
