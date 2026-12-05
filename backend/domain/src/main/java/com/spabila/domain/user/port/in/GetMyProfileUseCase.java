package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.GetMyProfileQuery;
import com.spabila.domain.user.model.UserProfile;

public interface GetMyProfileUseCase {

    UserProfile execute(GetMyProfileQuery query);
}
