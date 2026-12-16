package com.spabila.application.notification;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.service.NotificationFactory;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;

/** Avisos de la cuenta: alta, estado, contraseña, borrado y perfil. Se llama dentro de la unidad de trabajo de la operación. */
public class AccountNotifier {

    private final UserPort users;
    private final NotificationGate gate;
    private final NotificationFactory factory;

    public AccountNotifier(UserPort users, NotificationGate gate, NotificationFactory factory) {
        this.users = users;
        this.gate = gate;
        this.factory = factory;
    }

    /** Avisa a la persona de que su solicitud se recibió y a los administradores activos de que hay una nueva. */
    public void accountRequested(User user) {
        gate.enqueue(user, true, factory.accountRequested(user));
        users.findAll(UserStatus.ACTIVE).stream()
                .filter(u -> u.role().isAdmin())
                .forEach(admin -> gate.enqueue(admin, false, factory.adminNewRequest(admin, user)));
    }

    public void statusChanged(User updated, UserStatus previous) {
        Notification notice = factory.accountStatusChanged(updated, previous);
        if (notice != null) {
            gate.enqueue(updated, false, notice);
        }
    }

    public void passwordChanged(User user) {
        gate.enqueue(user, true, factory.passwordChanged(user));
    }

    public void passwordResetByAdmin(User user) {
        gate.enqueue(user, false, factory.passwordResetByAdmin(user));
    }

    /** Se llama antes de borrar la cuenta: el aviso lleva ya los datos del correo y no depende del usuario. */
    public void accountDeleted(User user) {
        gate.enqueue(user, false, factory.accountDeleted(user));
    }

    public void profileUpdated(User user) {
        gate.enqueue(user, true, factory.profileUpdated(user));
    }
}
