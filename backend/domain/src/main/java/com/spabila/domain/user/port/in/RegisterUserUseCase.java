package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.User;

public interface RegisterUserUseCase {

    /** Crea un usuario en estado PENDING. */
    User execute(RegisterUserCommand command);
}
