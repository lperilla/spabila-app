package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.util.Locale;
import java.util.Optional;

public class AuthenticateUserService implements AuthenticateUserUseCase {

    private final UserPort users;
    private final PasswordHasherPort hasher;
    /** Hash de relleno para tardar lo mismo cuando el correo no existe y no delatar qué cuentas hay. */
    private final String timingHash;

    public AuthenticateUserService(UserPort users, PasswordHasherPort hasher) {
        this.users = users;
        this.hasher = hasher;
        this.timingHash = hasher.hash("relleno-para-igualar-tiempos");
    }

    @Override
    public User execute(AuthenticateUserCommand command) {
        String email = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        String password = command.password() == null ? "" : command.password();

        Optional<UserCredentials> credentials = users.findCredentialsByEmail(email);
        String hash = credentials.map(UserCredentials::passwordHash).orElse(timingHash);
        boolean passwordMatches = hasher.matches(password, hash);
        if (credentials.isEmpty() || !passwordMatches) {
            throw new RuleViolationException("BAD_CREDENTIALS", "Correo o contraseña incorrectos");
        }

        // El estado de la cuenta solo se revela a quien conoce la contraseña.
        User user = credentials.get().user();
        return switch (user.status()) {
            case ACTIVE -> user;
            case PENDING -> throw new RuleViolationException("ACCOUNT_PENDING",
                    "Tu cuenta está pendiente de aprobación por un administrador");
            case REJECTED -> throw new RuleViolationException("ACCOUNT_REJECTED",
                    "Tu solicitud de acceso fue rechazada");
            case BLOCKED -> throw new RuleViolationException("ACCOUNT_BLOCKED", "Tu cuenta está bloqueada");
        };
    }
}
