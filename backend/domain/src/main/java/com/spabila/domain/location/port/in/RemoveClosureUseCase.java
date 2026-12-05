package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.RemoveClosureCommand;

public interface RemoveClosureUseCase {

    void execute(RemoveClosureCommand command);
}
