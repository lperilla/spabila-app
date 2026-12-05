package com.spabila.domain.location.port.in;

import com.spabila.domain.location.command.UpdateLocationCommand;
import com.spabila.domain.location.model.Location;

public interface UpdateLocationUseCase {

    Location execute(UpdateLocationCommand command);
}
