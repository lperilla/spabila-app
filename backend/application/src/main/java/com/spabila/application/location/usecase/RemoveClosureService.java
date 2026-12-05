package com.spabila.application.location.usecase;

import com.spabila.domain.location.command.RemoveClosureCommand;
import com.spabila.domain.location.model.Closure;
import com.spabila.domain.location.port.in.RemoveClosureUseCase;
import com.spabila.domain.location.port.out.ClosurePort;
import com.spabila.domain.shared.error.NotFoundException;

public class RemoveClosureService implements RemoveClosureUseCase {

    private final ClosurePort closures;

    public RemoveClosureService(ClosurePort closures) {
        this.closures = closures;
    }

    @Override
    public void execute(RemoveClosureCommand command) {
        Closure closure = closures.findById(command.closureId())
                .filter(c -> c.locationId() == command.locationId())
                .orElseThrow(() -> new NotFoundException("Closure", command.closureId()));
        closures.delete(closure.id());
    }
}
