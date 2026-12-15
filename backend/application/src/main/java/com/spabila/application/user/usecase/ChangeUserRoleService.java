package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangeUserRoleCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.ChangeUserRoleUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class ChangeUserRoleService implements ChangeUserRoleUseCase {

    private final UserPort users;

    public ChangeUserRoleService(UserPort users) {
        this.users = users;
    }

    @Override
    public User execute(ChangeUserRoleCommand command) {
        if (command.role() == null || command.role() == Role.SUPER_ADMIN) {
            throw new RuleViolationException("INVALID_ROLE", "Solo se puede asignar el rol de gestor o de usuario");
        }
        User target = ManagedUserGuard.load(users, command.actorId(), command.userId(), "cambiar el rol de", true);
        if (!target.isActive()) {
            throw new RuleViolationException("USER_NOT_ACTIVE", "Solo se puede cambiar el rol de una cuenta activa");
        }
        return target.role() == command.role() ? target : users.save(target.withRole(command.role()));
    }
}
