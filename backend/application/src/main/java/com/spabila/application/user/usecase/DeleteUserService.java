package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.user.command.DeleteUserCommand;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.DeleteUserUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class DeleteUserService implements DeleteUserUseCase {

    private final UserPort users;
    private final BookingPort bookings;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;

    public DeleteUserService(UserPort users, BookingPort bookings, UnitOfWorkPort unitOfWork,
                             AccountNotifier notifier) {
        this.users = users;
        this.bookings = bookings;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public void execute(DeleteUserCommand command) {
        User target = ManagedUserGuard.load(users, command.actorId(), command.userId(), "eliminar", true);
        unitOfWork.execute(() -> {
            notifier.accountDeleted(target);
            bookings.deleteByUser(target.id());
            users.delete(target.id());
            return null;
        });
    }
}
