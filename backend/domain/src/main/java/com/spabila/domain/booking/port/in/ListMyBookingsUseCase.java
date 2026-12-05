package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.model.MyBooking;

import java.util.List;

public interface ListMyBookingsUseCase {

    /** Reservas confirmadas del usuario que aún no han terminado, por orden de inicio. */
    List<MyBooking> execute(long userId);
}
