package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.port.out.UserPhotoPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
class PostgresUserPhotoAdapter implements UserPhotoPort {

    private final UserPhotoJpaRepository jpa;

    PostgresUserPhotoAdapter(UserPhotoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<ProfilePhoto> find(long userId) {
        return jpa.findById(userId).map(UserPhotoEntity::toDomain);
    }

    @Override
    public Optional<Instant> findUpdatedAt(long userId) {
        return jpa.findUpdatedAtByUserId(userId);
    }

    @Override
    @Transactional
    public void save(long userId, ProfilePhoto photo) {
        jpa.findById(userId).ifPresentOrElse(
                entity -> {
                    entity.apply(photo);
                    jpa.save(entity);
                },
                () -> jpa.save(UserPhotoEntity.fromDomain(userId, photo)));
    }

    @Override
    public void delete(long userId) {
        jpa.deleteById(userId);
    }
}
