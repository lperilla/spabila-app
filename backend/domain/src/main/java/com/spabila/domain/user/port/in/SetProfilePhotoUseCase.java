package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.SetProfilePhotoCommand;
import com.spabila.domain.user.model.UserProfile;

public interface SetProfilePhotoUseCase {

    UserProfile execute(SetProfilePhotoCommand command);
}
