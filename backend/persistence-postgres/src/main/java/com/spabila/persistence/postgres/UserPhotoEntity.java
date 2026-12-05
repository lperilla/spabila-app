package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.ProfilePhoto;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_photo")
class UserPhotoEntity {

    @Id
    @Column(name = "user_id")
    Long userId;

    @Column(name = "content_type", nullable = false)
    String contentType;

    @Column(nullable = false)
    byte[] data;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    static UserPhotoEntity fromDomain(long userId, ProfilePhoto photo) {
        var entity = new UserPhotoEntity();
        entity.userId = userId;
        entity.apply(photo);
        return entity;
    }

    void apply(ProfilePhoto photo) {
        contentType = photo.contentType();
        data = photo.data();
        updatedAt = photo.updatedAt();
    }

    ProfilePhoto toDomain() {
        return new ProfilePhoto(contentType, data, updatedAt);
    }
}
