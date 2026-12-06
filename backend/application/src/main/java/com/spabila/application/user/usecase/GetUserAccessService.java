package com.spabila.application.user.usecase;

import com.spabila.domain.user.model.UserAccess;
import com.spabila.domain.user.port.in.GetUserAccessUseCase;
import com.spabila.domain.user.port.out.UserPort;

public class GetUserAccessService implements GetUserAccessUseCase {

    private final UserPort users;

    public GetUserAccessService(UserPort users) {
        this.users = users;
    }

    @Override
    public UserAccess execute(long userId) {
        return users.findById(userId).map(UserAccess::of).orElse(UserAccess.NONE);
    }
}
