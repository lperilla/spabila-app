package com.spabila.application.user.usecase;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.domain.notification.port.out.UnitOfWorkPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.user.command.UpdateProfileCommand;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import com.spabila.domain.user.port.out.UserPhotoPort;
import com.spabila.domain.user.port.out.UserPort;

public class UpdateProfileService implements UpdateProfileUseCase {

    private final UserPort users;
    private final UserPhotoPort photos;
    private final UnitOfWorkPort unitOfWork;
    private final AccountNotifier notifier;

    public UpdateProfileService(UserPort users, UserPhotoPort photos, UnitOfWorkPort unitOfWork,
                                AccountNotifier notifier) {
        this.users = users;
        this.photos = photos;
        this.unitOfWork = unitOfWork;
        this.notifier = notifier;
    }

    @Override
    public UserProfile execute(UpdateProfileCommand command) {
        var user = users.findById(command.userId()).orElseThrow(() -> new NotFoundException("User", command.userId()));
        var updated = user.withProfile(command.fullName(), command.phone(), command.jobTitle());
        // Solo se guarda y se avisa si algo cambió de verdad: pulsar «Guardar» sin tocar nada no manda correo.
        var saved = updated.equals(user) ? user : unitOfWork.execute(() -> {
            var result = users.save(updated);
            notifier.profileUpdated(result);
            return result;
        });
        return new UserProfile(saved, photos.findUpdatedAt(saved.id()).orElse(null));
    }
}
