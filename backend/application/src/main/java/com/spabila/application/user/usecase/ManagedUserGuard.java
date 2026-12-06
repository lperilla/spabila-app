package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

/** Reglas comunes de las acciones de un administrador sobre otra cuenta: ni la suya ni la de otro administrador. */
final class ManagedUserGuard {

    private ManagedUserGuard() {
    }

    static User load(UserPort users, long actorId, long userId, String action) {
        User target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (target.id() == actorId) {
            throw new RuleViolationException("CANNOT_CHANGE_SELF", "No puedes " + action + " tu propia cuenta");
        }
        if (target.role() == Role.ADMIN) {
            throw new RuleViolationException("ADMIN_PROTECTED", "No se puede " + action + " la cuenta de un administrador");
        }
        return target;
    }
}
