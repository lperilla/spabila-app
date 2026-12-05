package com.spabila.application.user.usecase;

import com.spabila.domain.user.model.User;
import com.spabila.domain.user.port.in.IsUserActiveUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class IsUserActiveService implements IsUserActiveUseCase {

    private final UserPort users;

    public IsUserActiveService(UserPort users) {
        this.users = users;
    }

    @Override
    public boolean execute(long userId) {
        return users.findById(userId).map(User::isActive).orElse(false);
    }
}
