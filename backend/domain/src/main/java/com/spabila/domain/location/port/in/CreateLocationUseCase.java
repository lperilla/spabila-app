package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.CreateLocationCommand;
import com.spabila.domain.location.model.Location;

public interface CreateLocationUseCase {

    Location execute(CreateLocationCommand command);
}
