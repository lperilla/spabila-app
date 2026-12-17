package com.spabila.domain.booking.port.in;

import com.spabila.domain.booking.command.UpdateBookingSeriesCommand;
import com.spabila.domain.booking.model.SeriesPreview;

public interface PreviewBookingSeriesUpdateUseCase {

    /** Qué pasaría con cada fecha al aplicar el cambio, sin guardar nada (la política de conflictos no influye). */
    SeriesPreview execute(UpdateBookingSeriesCommand command);
}
