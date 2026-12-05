package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.RemoveProfilePhotoCommand;
import com.spabila.domain.user.model.UserProfile;

public interface RemoveProfilePhotoUseCase {

    UserProfile execute(RemoveProfilePhotoCommand command);
}
