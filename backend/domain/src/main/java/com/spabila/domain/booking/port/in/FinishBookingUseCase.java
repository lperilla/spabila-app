package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.FinishBookingCommand;
import com.spabila.domain.booking.model.Booking;

public interface FinishBookingUseCase {

    Booking execute(FinishBookingCommand command);
}
