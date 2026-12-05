package com.spabila.application.user.usecase;

import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import com.spabila.domain.user.port.out.UserPort;

import java.util.List;

public class ListUsersService implements ListUsersUseCase {

    private final UserPort users;

    public ListUsersService(UserPort users) {
        this.users = users;
    }

    @Override
    public List<User> execute(UserStatus status) {
        return users.findAll(status);
    }
}
