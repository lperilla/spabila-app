package com.spabila.domain.user.port.in;

import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;

import java.util.List;

public interface ListUsersUseCase {

    /** @param status filtro opcional (null = todos) */
    List<User> execute(UserStatus status);
}
