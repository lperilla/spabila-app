package com.spabila.persistence.postgres;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
class PostgresUserAdapter implements UserPort {

    private final UserJpaRepository jpa;

    PostgresUserAdapter(UserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findById(long id) {
        return jpa.findById(id).map(UserEntity::toDomain);
    }

    @Override
    public Optional<UserCredentials> findCredentialsByEmail(String email) {
        return jpa.findByEmailIgnoreCase(email).map(UserEntity::toCredentials);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmailIgnoreCase(email);
    }

    @Override
    public User create(User user, String passwordHash) {
        try {
            return jpa.saveAndFlush(UserEntity.fromDomain(user, passwordHash)).toDomain();
        } catch (DataIntegrityViolationException e) {
            // Dos registros simultáneos con el mismo correo: gana el primero.
            throw new RuleViolationException("EMAIL_TAKEN", "Ya existe una cuenta con ese correo");
        }
    }

    @Override
    public User save(User user) {
        UserEntity entity = jpa.findById(user.id()).orElseThrow(() -> new NotFoundException("User", user.id()));
        entity.fullName = user.fullName();
        entity.role = user.role().name();
        entity.status = user.status().name();
        entity.phone = user.phone();
        entity.jobTitle = user.jobTitle();
        return jpa.save(entity).toDomain();
    }

    @Override
    public void updatePasswordHash(long userId, String passwordHash, Instant at) {
        UserEntity entity = jpa.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        entity.passwordHash = passwordHash;
        entity.mustChangePassword = false;
        entity.credentialsResetAt = at;
        jpa.save(entity);
    }

    @Override
    public void resetPassword(long userId, String passwordHash, Instant at) {
        UserEntity entity = jpa.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        entity.passwordHash = passwordHash;
        entity.mustChangePassword = true;
        entity.credentialsResetAt = at;
        jpa.save(entity);
    }

    @Override
    public void delete(long userId) {
        jpa.deleteById(userId);
        jpa.flush();
    }

    @Override
    public List<User> findAll(UserStatus status) {
        var entities = status == null ? jpa.findAllByOrderByIdDesc() : jpa.findByStatusOrderByIdDesc(status.name());
        return entities.stream().map(UserEntity::toDomain).toList();
    }

    @Override
    public List<User> findAllByIds(Collection<Long> ids) {
        return jpa.findAllById(ids).stream().map(UserEntity::toDomain).toList();
    }
}
