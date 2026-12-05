package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.command.RemoveProfilePhotoCommand;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.RemoveProfilePhotoUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

public class RemoveProfilePhotoService implements RemoveProfilePhotoUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;

    public RemoveProfilePhotoService(UserPort users, UserPhotoPort photos) {
        this.users = users;
        this.photos = photos;
    }

    @Override
    public UserProfile execute(RemoveProfilePhotoCommand command) {
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        photos.delete(user.id());
        return new UserProfile(user, null);
    }
}
