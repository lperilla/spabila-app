package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.user.command.ResetUserPasswordCommand;
import com.spabila.domain.user.model.TemporaryPassword;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.ResetUserPasswordUseCase;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;
import java.util.random.RandomGenerator;

public class ResetUserPasswordService implements ResetUserPasswordUseCase {

    private final UserPort users;
    private final PasswordHasherPort hasher;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;
    private final Clock clock;
    private final RandomGenerator random;

    public ResetUserPasswordService(UserPort users, PasswordHasherPort hasher, UnitOfWorkPort unitOfWork,
                                    AccountNotifier notifier, Clock clock, RandomGenerator random) {
        this.users = users;
        this.hasher = hasher;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
        this.clock = clock;
        this.random = random;
    }

    @Override
    public String execute(ResetUserPasswordCommand command) {
        User target = ManagedUserGuard.load(users, command.actorId(), command.userId(), "restablecer la contraseña de", true);
        String temporary = TemporaryPassword.generate(random, target.email(), target.fullName());
        String hash = hasher.hash(temporary);
        unitOfWork.execute(() -> {
            users.resetPassword(target.id(), hash, clock.instant());
            notifier.passwordResetByAdmin(target);
            return null;
        });
        return temporary;
    }
}
