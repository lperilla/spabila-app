package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.model.BookingSummary;

import java.util.List;

public interface ListUpcomingBookingsUseCase {

    /** Reservas confirmadas que aún no han terminado, de todos los usuarios. */
    List<BookingSummary> execute();
}
