package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.out.UserPort;

/**
 * Reglas comunes de las acciones de quien administra sobre otra cuenta: nunca la suya, y solo sobre quien su rol
 * permite gestionar (el gestor, a usuarios; el superadministrador, a usuarios y gestores).
 */
final class ManagedUserGuard {

    private ManagedUserGuard() {
    }

    /** @param superAdminOnly la acción exige además ser superadministrador (eliminar, restablecer contraseña, cambiar el rol) */
    static User load(UserPort users, long actorId, long userId, String action, boolean superAdminOnly) {
        User actor = users.findById(actorId).orElseThrow(() -> new NotFoundException("User", actorId));
        if (superAdminOnly && !actor.role().isSuperAdmin()) {
            throw new RuleViolationException("SUPER_ADMIN_REQUIRED", "Solo un superadministrador puede " + action
                    + " una cuenta");
        }
        User target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (target.id() == actorId) {
            throw new RuleViolationException("CANNOT_CHANGE_SELF", "No puedes " + action + " tu propia cuenta");
        }
        if (!actor.role().canManage(target.role())) {
            throw new RuleViolationException("ADMIN_PROTECTED", "No se puede " + action + " esa cuenta");
        }
        return target;
    }
}
