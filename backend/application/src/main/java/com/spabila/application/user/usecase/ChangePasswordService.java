package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

public class ChangePasswordService implements ChangePasswordUseCase {

    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD = 72; // límite de bcrypt

    private final UserPort users;
    private final PasswordHasherPort hasher;

    public ChangePasswordService(UserPort users, PasswordHasherPort hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    @Override
    public void execute(ChangePasswordCommand command) {
        String next = command.newPassword();
        if (next == null || next.length() < MIN_PASSWORD || next.length() > MAX_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener entre " + MIN_PASSWORD + " y " + MAX_PASSWORD + " caracteres");
        }
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        var credentials = users.findCredentialsByEmail(user.email())
                .orElseThrow(() -> new NotFoundException("User", command.userId()));
        if (command.currentPassword() == null
                || !hasher.matches(command.currentPassword(), credentials.passwordHash())) {
            throw new RuleViolationException("WRONG_PASSWORD", "La contraseña actual no es correcta");
        }
        if (next.equals(command.currentPassword())) {
            throw new RuleViolationException("SAME_PASSWORD", "La contraseña nueva debe ser distinta de la actual");
        }
        users.updatePasswordHash(user.id(), hasher.hash(next));
    }
}
