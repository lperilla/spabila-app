package com.spabila.domain.user.model;

import java.time.Instant;

/**
 * Lo que hace falta saber de una cuenta para dejar pasar una sesión abierta: si sigue activa, si debe
 * cambiar una contraseña temporal, cuándo se restableció (las sesiones anteriores no valen) y su rol actual
 * (un cambio de rol surte efecto en la siguiente petición, sin volver a entrar). {@code role} puede ser null si no se conoce.
 */
public record UserAccess(boolean active, boolean mustChangePassword, Instant credentialsResetAt, Role role) {

    public static final UserAccess NONE = new UserAccess(false, false, null, null);

    public UserAccess(boolean active, boolean mustChangePassword, Instant credentialsResetAt) {
        this(active, mustChangePassword, credentialsResetAt, null);
    }

    public static UserAccess of(User user) {
        return new UserAccess(user.isActive(), user.mustChangePassword(), user.credentialsResetAt(), user.role());
    }
}
