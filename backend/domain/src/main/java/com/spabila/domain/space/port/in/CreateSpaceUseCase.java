package com.spabila.domain.space.port.in;

import com.spabila.domain.space.command.CreateSpaceCommand;
import com.spabila.domain.space.model.Space;

public interface CreateSpaceUseCase {

    Space execute(CreateSpaceCommand command);
}
