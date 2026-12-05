package com.spabila.domain.user.port.out;

import com.spabila.domain.user.model.ProfilePhoto;

import java.time.Instant;
import java.util.Optional;

public interface UserPhotoPort {

    Optional<ProfilePhoto> find(long userId);

    /** Solo la fecha de cambio, sin leer la imagen. */
    Optional<Instant> findUpdatedAt(long userId);

    /** Crea o reemplaza la foto de la persona. */
    void save(long userId, ProfilePhoto photo);

    void delete(long userId);
}
