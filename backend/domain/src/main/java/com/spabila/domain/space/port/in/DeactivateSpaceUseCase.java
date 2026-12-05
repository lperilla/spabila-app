package com.spabila.domain.space.port.in;

import com.spabila.domain.space.model.Space;

public interface DeactivateSpaceUseCase {

    /** @throws com.spabila.domain.shared.error.AffectsBookingsException si hay reservas futuras en el espacio */
    Space execute(long spaceId);
}
