package com.spabila.domain.space.port.in;

import com.spabila.domain.space.command.UpdateSpaceCommand;
import com.spabila.domain.space.model.Space;

public interface UpdateSpaceUseCase {

    Space execute(UpdateSpaceCommand command);
}
