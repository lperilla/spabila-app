package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.ChangeUserRoleCommand;
import com.spabila.domain.user.model.User;

public interface ChangeUserRoleUseCase {

    /** Hace gestor a un usuario o devuelve un gestor a usuario. Solo un superadministrador, y sobre una cuenta activa. */
    User execute(ChangeUserRoleCommand command);
}
