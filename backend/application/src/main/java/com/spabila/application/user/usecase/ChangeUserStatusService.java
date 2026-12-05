package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class ChangeUserStatusService implements ChangeUserStatusUseCase {

    private final UserPort users;

    public ChangeUserStatusService(UserPort users) {
        this.users = users;
    }

    @Override
    public User execute(ChangeUserStatusCommand command) {
        User target = users.findById(command.userId())
                .orElseThrow(() -> new NotFoundException("User", command.userId()));
        if (target.id() == command.actorId()) {
            throw new RuleViolationException("CANNOT_CHANGE_SELF", "No puedes cambiar el estado de tu propia cuenta");
        }
        if (target.role() == Role.ADMIN) {
            throw new RuleViolationException("ADMIN_PROTECTED", "No se puede cambiar el estado de un administrador");
        }
        return users.save(target.withStatus(command.status()));
    }
}
