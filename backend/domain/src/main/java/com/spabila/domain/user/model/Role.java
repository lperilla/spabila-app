package com.spabila.domain.user.model;

/**
 * SUPER_ADMIN (superadministrador): todo, incluida la seguridad, los gestores y las cuentas. ADMIN (gestor): sitio,
 * lugares, salas, reservas y aprobación de usuarios. USER: reserva y gestiona lo suyo.
 */
public enum Role {
    SUPER_ADMIN,
    ADMIN,
    USER;

    /** Gestiona el sitio y a las personas usuarias (gestor o superadministrador). */
    public boolean isAdmin() {
        return this != USER;
    }

    public boolean isSuperAdmin() {
        return this == SUPER_ADMIN;
    }

    /** A quién puede aprobar, bloquear o rechazar: el gestor solo a usuarios; el superadministrador, a todos menos a otros superadministradores. */
    public boolean canManage(Role target) {
        return switch (this) {
            case SUPER_ADMIN -> target != SUPER_ADMIN;
            case ADMIN -> target == USER;
            case USER -> false;
        };
    }
}
