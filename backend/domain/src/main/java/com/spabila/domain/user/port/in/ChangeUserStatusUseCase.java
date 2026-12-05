package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.model.User;

public interface ChangeUserStatusUseCase {

    User execute(ChangeUserStatusCommand command);
}
