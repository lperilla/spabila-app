package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.ReplaceOpeningHoursCommand;
import com.spabila.domain.location.model.OpeningSlot;

import java.util.List;

public interface ReplaceOpeningHoursUseCase {

    /** @throws com.spabila.domain.shared.error.AffectsBookingsException si dejaría inválidas reservas futuras */
    List<OpeningSlot> execute(ReplaceOpeningHoursCommand command);
}
