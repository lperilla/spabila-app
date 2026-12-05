package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.ChangePasswordCommand;

public interface ChangePasswordUseCase {

    void execute(ChangePasswordCommand command);
}
