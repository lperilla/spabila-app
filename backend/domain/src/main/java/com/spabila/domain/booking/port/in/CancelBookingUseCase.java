package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.CancelBookingCommand;
import com.spabila.domain.booking.model.Booking;

public interface CancelBookingUseCase {

    Booking execute(CancelBookingCommand command);
}
