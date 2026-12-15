package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class ChangeUserStatusService implements ChangeUserStatusUseCase {

    private final UserPort users;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;

    public ChangeUserStatusService(UserPort users, UnitOfWorkPort unitOfWork, AccountNotifier notifier) {
        this.users = users;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public User execute(ChangeUserStatusCommand command) {
        User target = ManagedUserGuard.load(users, command.actorId(), command.userId(),
                "cambiar el estado de", false);
        User changed = target.withStatus(command.status());
        return unitOfWork.execute(() -> {
            User saved = users.save(changed);
            notifier.statusChanged(saved, target.status());
            return saved;
        });
    }
}
