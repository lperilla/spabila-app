package com.spabila.domain.location.port.in;

import com.spabila.domain.location.model.Location;

public interface ActivateLocationUseCase {

    Location execute(long locationId);
}
