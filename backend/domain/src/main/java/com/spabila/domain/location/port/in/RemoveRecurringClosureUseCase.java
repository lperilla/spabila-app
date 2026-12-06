package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.RemoveRecurringClosureCommand;

public interface RemoveRecurringClosureUseCase {

    void execute(RemoveRecurringClosureCommand command);
}
