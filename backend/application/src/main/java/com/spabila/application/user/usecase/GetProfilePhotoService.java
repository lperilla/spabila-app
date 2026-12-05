package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.GetProfilePhotoQuery;
import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.port.in.GetProfilePhotoUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

public class GetProfilePhotoService implements GetProfilePhotoUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;

    public GetProfilePhotoService(UserPort users, UserPhotoPort photos) {
        this.users = users;
        this.photos = photos;
    }

    @Override
    public ProfilePhoto execute(GetProfilePhotoQuery query) {
        var requester = users.findById(query.requesterId())
                .orElseThrow(() -> new NotFoundException("User", query.requesterId()));
        if (requester.id() != query.userId() && requester.role() != Role.ADMIN) {
            throw new RuleViolationException("NOT_OWNER", "Solo la propia persona o un administrador ve esta foto");
        }
        return photos.find(query.userId()).orElseThrow(() -> new NotFoundException("Photo", query.userId()));
    }
}
