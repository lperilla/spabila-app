package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;

/** La contraseña no forma parte del dominio: la gestiona el adaptador de persistencia. */
public record User(Long id, String email, String fullName, Role role, UserStatus status) {

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public User withStatus(UserStatus target) {
        if (!isAllowed(status, target)) {
            throw new RuleViolationException("INVALID_TRANSITION",
                    "No se puede pasar de " + status + " a " + target);
        }
        return new User(id, email, fullName, role, target);
    }

    private static boolean isAllowed(UserStatus from, UserStatus to) {
        return switch (from) {
            case PENDING -> to == UserStatus.ACTIVE || to == UserStatus.REJECTED;
            case REJECTED -> to == UserStatus.ACTIVE;
            case ACTIVE -> to == UserStatus.BLOCKED;
            case BLOCKED -> to == UserStatus.ACTIVE;
        };
    }
}
