package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.DeleteUserCommand;

public interface DeleteUserUseCase {

    /**
     * Borra la cuenta y todas sus reservas. No se puede borrar la propia cuenta ni la de un administrador.
     *
     * @throws com.spabila.domain.shared.error.NotFoundException si no existe
     * @throws com.spabila.domain.shared.error.RuleViolationException CANNOT_CHANGE_SELF o ADMIN_PROTECTED
     */
    void execute(DeleteUserCommand command);
}
