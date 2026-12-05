package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.command.SetProfilePhotoCommand;
import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.SetProfilePhotoUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

import java.time.Clock;

public class SetProfilePhotoService implements SetProfilePhotoUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;
    private final Clock clock;

    public SetProfilePhotoService(UserPort users, UserPhotoPort photos, Clock clock) {
        this.users = users;
        this.photos = photos;
        this.clock = clock;
    }

    @Override
    public UserProfile execute(SetProfilePhotoCommand command) {
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        var photo = ProfilePhoto.of(command.data(), clock.instant());
        photos.save(user.id(), photo);
        return new UserProfile(user, photo.updatedAt());
    }
}
