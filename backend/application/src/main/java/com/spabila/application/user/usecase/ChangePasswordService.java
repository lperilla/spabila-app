package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.user.model.PasswordPolicy;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;

public class ChangePasswordService implements ChangePasswordUseCase {

    private final UserPort users;
    private final PasswordHasherPort hasher;
    private final Clock clock;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;

    public ChangePasswordService(UserPort users, PasswordHasherPort hasher, Clock clock,
                                 UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public void execute(ChangePasswordCommand command) {
        String next = command.newPassword();
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        PasswordPolicy.validate(next, user.email(), user.fullName());
        var credentials = users.findCredentialsByEmail(user.email())
                .orElseThrow(() -> new NotFoundException("User", command.userId()));
        if (command.currentPassword() == null
                || !hasher.matches(command.currentPassword(), credentials.passwordHash())) {
            throw new RuleViolationException("WRONG_PASSWORD", "La contraseña actual no es correcta");
        }
        if (next.equals(command.currentPassword())) {
            throw new RuleViolationException("SAME_PASSWORD", "La contraseña nueva debe ser distinta de la actual");
        }
        String hash = hasher.hash(next);
        unitOfWork.execute(() -> {
            // Cambiar la contraseña cierra las demás sesiones de la cuenta (la de quien la cambia se renueva en el adaptador web).
            users.updatePasswordHash(user.id(), hash, clock.instant());
            notifier.passwordChanged(user);
            return null;
        });
    }
}
