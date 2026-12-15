package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.TooManyAttemptsException;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

public class AuthenticateUserService implements AuthenticateUserUseCase {

    private final UserPort users;
    private final PasswordHasherPort hasher;
    private final LoginAttemptPort attempts;
    private final Clock clock;
    /** Hash de relleno para tardar lo mismo cuando el correo no existe y no delatar qué cuentas hay. */
    private final String timingHash;

    public AuthenticateUserService(UserPort users, PasswordHasherPort hasher, LoginAttemptPort attempts, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.attempts = attempts;
        this.clock = clock;
        this.timingHash = hasher.hash("relleno-para-igualar-tiempos");
    }

    @Override
    public User execute(AuthenticateUserCommand command) {
        String email = command.email() == null ? "" : command.email().trim().toLowerCase(Locale.ROOT);
        String password = command.password() == null ? "" : command.password();

        Instant now = clock.instant();
        // Un correo vacío o más largo que el de cualquier cuenta no se registra (no puede existir ni debe llenar la tabla).
        boolean tracked = !email.isEmpty() && email.length() <= LoginAttempt.MAX_EMAIL_LENGTH;
        Optional<LoginAttempt> previous = tracked ? attempts.find(email) : Optional.empty();
        // Bloqueado: se rechaza sin comprobar la contraseña (ni siquiera la correcta), y sin gastar BCrypt.
        if (previous.isPresent() && previous.get().isLockedAt(now)) {
            throw new TooManyAttemptsException(previous.get().remainingAt(now));
        }

        Optional<UserCredentials> credentials = users.findCredentialsByEmail(email);
        String hash = credentials.map(UserCredentials::passwordHash).orElse(timingHash);
        boolean passwordMatches = hasher.matches(password, hash);
        if (credentials.isEmpty() || !passwordMatches) {
            if (tracked) {
                registerFailure(previous, email, now);
            }
            throw new RuleViolationException("BAD_CREDENTIALS", "Correo o contraseña incorrectos");
        }
        previous.ifPresent(p -> attempts.clear(email));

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

    private void registerFailure(Optional<LoginAttempt> previous, String email, Instant now) {
        LoginAttempt current = previous.map(p -> p.failedAt(now)).orElseGet(() -> LoginAttempt.firstFailure(email, now));
        attempts.save(current);
        attempts.deleteLastFailureBefore(now.minus(LoginAttempt.RETENTION));
        // El fallo que agota los intentos ya avisa del bloqueo: no revela nada de la cuenta.
        if (current.isLockedAt(now)) {
            throw new TooManyAttemptsException(current.remainingAt(now));
        }
    }
}
