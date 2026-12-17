package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.Booking;

import java.util.List;

public interface UpdateBookingSeriesUseCase {

    /**
     * Todo o nada: devuelve las reservas modificadas por orden de inicio.
     *
     * @throws com.spabila.domain.shared.error.SeriesUpdateConflictException si alguna ocurrencia afectada no es válida
     */
    List<Booking> execute(UpdateBookingSeriesCommand command);
}
