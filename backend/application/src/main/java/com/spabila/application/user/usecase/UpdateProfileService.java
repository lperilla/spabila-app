package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.command.UpdateProfileCommand;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

public class UpdateProfileService implements UpdateProfileUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;

    public UpdateProfileService(UserPort users, UserPhotoPort photos) {
        this.users = users;
        this.photos = photos;
    }

    @Override
    public UserProfile execute(UpdateProfileCommand command) {
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        var saved = users.save(user.withProfile(command.fullName(), command.phone(), command.jobTitle()));
        return new UserProfile(saved, photos.findUpdatedAt(saved.id()).orElse(null));
    }
}
