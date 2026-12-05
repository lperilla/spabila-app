package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.Booking;

import java.util.List;

public interface CreateRecurringBookingUseCase {

    /** Crea todas las ocurrencias o ninguna, y las devuelve por orden de inicio. */
    List<Booking> execute(CreateRecurringBookingCommand command);
}
