package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.command.GetMyProfileQuery;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

public class GetMyProfileService implements GetMyProfileUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;

    public GetMyProfileService(UserPort users, UserPhotoPort photos) {
        this.users = users;
        this.photos = photos;
    }

    @Override
    public UserProfile execute(GetMyProfileQuery query) {
        var user = users.findById(query.userId()).orElseThrow(() -> new NotFoundException("User", query.userId()));
        return new UserProfile(user, photos.findUpdatedAt(user.id()).orElse(null));
    }
}
