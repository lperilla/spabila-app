package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.time.Instant;

/**
 * La contraseña no forma parte del dominio: la gestiona el adaptador de persistencia.
 * Teléfono y cargo son opcionales (vacío = sin dato). {@code mustChangePassword} indica que la contraseña es
 * temporal (la fijó un administrador) y {@code credentialsResetAt} cuándo ocurrió: las sesiones anteriores caducan.
 */
public record User(Long id, String email, String fullName, Role role, UserStatus status,
                   String phone, String jobTitle, boolean mustChangePassword, Instant credentialsResetAt) {

    public static final int MAX_NAME = 150;
    public static final int MAX_PHONE = 30;
    public static final int MAX_JOB_TITLE = 100;

    public User {
        phone = clean(phone, MAX_PHONE, "El teléfono");
        jobTitle = clean(jobTitle, MAX_JOB_TITLE, "El cargo");
    }

    /** Usuario con contraseña propia (sin restablecimiento pendiente). */
    public User(Long id, String email, String fullName, Role role, UserStatus status,
                String phone, String jobTitle) {
        this(id, email, fullName, role, status, phone, jobTitle, false, null);
    }

    /** Usuario sin datos de perfil opcionales. */
    public User(Long id, String email, String fullName, Role role, UserStatus status) {
        this(id, email, fullName, role, status, null, null);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public User withStatus(UserStatus target) {
        if (!isAllowed(status, target)) {
            throw new RuleViolationException("INVALID_TRANSITION",
                    "No se puede pasar de " + status + " a " + target);
        }
        return new User(id, email, fullName, role, target, phone, jobTitle, mustChangePassword, credentialsResetAt);
    }

    public User withRole(Role target) {
        return new User(id, email, fullName, target, status, phone, jobTitle, mustChangePassword, credentialsResetAt);
    }

    /** Cambia los datos que la persona edita en su perfil. El correo, el rol y el estado no se tocan. */
    public User withProfile(String newFullName, String newPhone, String newJobTitle) {
        String name = newFullName == null ? "" : newFullName.trim();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new IllegalArgumentException("El nombre es obligatorio (máximo " + MAX_NAME + " caracteres)");
        }
        return new User(id, email, name, role, status, newPhone, newJobTitle, mustChangePassword, credentialsResetAt);
    }

    private static String clean(String value, int max, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(label + " admite como máximo " + max + " caracteres");
        }
        return trimmed;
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
