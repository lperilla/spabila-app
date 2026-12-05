package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.UpdateBookingCommand;
import com.spabila.domain.booking.model.Booking;

public interface UpdateBookingUseCase {

    Booking execute(UpdateBookingCommand command);
}
