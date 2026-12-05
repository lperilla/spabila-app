package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.ExtendBookingCommand;
import com.spabila.domain.booking.model.Booking;

public interface ExtendBookingUseCase {

    Booking execute(ExtendBookingCommand command);
}
