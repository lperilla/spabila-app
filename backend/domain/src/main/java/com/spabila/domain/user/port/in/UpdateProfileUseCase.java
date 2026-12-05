package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.UpdateProfileCommand;
import com.spabila.domain.user.model.UserProfile;

public interface UpdateProfileUseCase {

    UserProfile execute(UpdateProfileCommand command);
}
