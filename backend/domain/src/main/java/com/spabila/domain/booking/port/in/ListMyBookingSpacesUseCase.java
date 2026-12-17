package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.SearchMyBookingsQuery;
import com.spabila.domain.booking.model.MyBookingSpace;

import java.util.List;

public interface ListMyBookingSpacesUseCase {

    /**
     * Salas distintas con al menos una reserva del usuario que cumple los filtros, por lugar y nombre. Se ignoran la
     * sala, el orden y la página de la consulta: las opciones salen de todas las reservas coincidentes.
     */
    List<MyBookingSpace> execute(SearchMyBookingsQuery query);
}
