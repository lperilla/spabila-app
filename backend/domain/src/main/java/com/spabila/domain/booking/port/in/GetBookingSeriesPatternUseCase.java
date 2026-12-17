package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.GetBookingSeriesPatternQuery;
import com.spabila.domain.booking.model.RecurrencePattern;

import java.util.Optional;

public interface GetBookingSeriesPatternUseCase {

    /**
     * Patrón deducido de esta reserva y las siguientes que no han empezado; vacío si no es de una serie o las fechas no
     * siguen un patrón regular.
     */
    Optional<RecurrencePattern> execute(GetBookingSeriesPatternQuery query);
}
