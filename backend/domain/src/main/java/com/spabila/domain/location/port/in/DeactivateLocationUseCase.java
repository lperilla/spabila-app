package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.Location;

public interface DeactivateLocationUseCase {

    /** @throws com.spabila.domain.shared.error.AffectsBookingsException si hay reservas futuras en el lugar */
    Location execute(long locationId);
}
