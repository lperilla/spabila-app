package com.spabila.application.location.usecase;

import com.spabila.domain.location.command.RemoveRecurringClosureCommand;
import com.spabila.domain.location.model.RecurringClosure;
import com.spabila.domain.location.port.in.RemoveRecurringClosureUseCase;
import com.spabila.domain.location.port.out.RecurringClosurePort;
import com.spabila.domain.shared.error.NotFoundException;

public class RemoveRecurringClosureService implements RemoveRecurringClosureUseCase {

    private final RecurringClosurePort closures;

    public RemoveRecurringClosureService(RecurringClosurePort closures) {
        this.closures = closures;
    }

    @Override
    public void execute(RemoveRecurringClosureCommand command) {
        RecurringClosure closure = closures.findById(command.closureId())
                .filter(c -> c.locationId() == command.locationId())
                .orElseThrow(() -> new NotFoundException("RecurringClosure", command.closureId()));
        closures.delete(closure.id());
    }
}
