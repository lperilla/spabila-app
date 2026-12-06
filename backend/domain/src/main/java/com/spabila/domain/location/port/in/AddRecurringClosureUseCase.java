package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.AddRecurringClosureCommand;
import com.spabila.domain.location.model.RecurringClosure;

public interface AddRecurringClosureUseCase {

    /** @throws com.spabila.domain.shared.error.AffectsBookingsException si afecta a reservas futuras */
    RecurringClosure execute(AddRecurringClosureCommand command);
}
