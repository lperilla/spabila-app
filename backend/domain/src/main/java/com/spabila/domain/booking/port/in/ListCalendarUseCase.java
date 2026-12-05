package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.ListCalendarQuery;
import com.spabila.domain.booking.model.CalendarEntry;

import java.util.List;

public interface ListCalendarUseCase {

    /** Reservas confirmadas de un lugar (o de uno de sus espacios) dentro de un rango, por orden de inicio. */
    List<CalendarEntry> execute(ListCalendarQuery query);
}
