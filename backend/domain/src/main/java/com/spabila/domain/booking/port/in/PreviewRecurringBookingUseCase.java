package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.CreateRecurringBookingCommand;
import com.spabila.domain.booking.model.SeriesPreview;

public interface PreviewRecurringBookingUseCase {

    /** Las fechas de la serie y cuáles tienen conflicto, sin guardar nada. */
    SeriesPreview execute(CreateRecurringBookingCommand command);
}
