package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.CreateBookingCommand;
import com.spabila.domain.booking.model.Booking;

public interface CreateBookingUseCase {

    Booking execute(CreateBookingCommand command);
}
