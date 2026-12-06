package com.spabila.domain.user.model;

import java.time.Instant;

/**
 * Lo que hace falta saber de una cuenta para dejar pasar una sesión abierta: si sigue activa, si debe
 * cambiar una contraseña temporal y cuándo se restableció (las sesiones anteriores no valen).
 */
public record UserAccess(boolean active, boolean mustChangePassword, Instant credentialsResetAt) {

    public static final UserAccess NONE = new UserAccess(false, false, null);

    public static UserAccess of(User user) {
        return new UserAccess(user.isActive(), user.mustChangePassword(), user.credentialsResetAt());
    }
}
