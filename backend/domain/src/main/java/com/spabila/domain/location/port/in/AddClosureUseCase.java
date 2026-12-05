package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.AddClosureCommand;
import com.spabila.domain.location.model.Closure;

public interface AddClosureUseCase {

    /** @throws com.spabila.domain.shared.error.AffectsBookingsException si afecta a reservas futuras */
    Closure execute(AddClosureCommand command);
}
