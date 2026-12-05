package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.model.User;

public interface AuthenticateUserUseCase {

    /**
     * Verifica correo y contraseña y que la cuenta esté activa.
     *
     * @throws com.spabila.domain.shared.error.RuleViolationException con código BAD_CREDENTIALS, o
     *         ACCOUNT_PENDING / ACCOUNT_REJECTED / ACCOUNT_BLOCKED (estos últimos solo si la contraseña es correcta)
     */
    User execute(AuthenticateUserCommand command);
}
