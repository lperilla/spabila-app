package com.spabila.persistence.postgres;

import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "app_user")
class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, unique = true)
    String email;

    @Column(name = "password_hash", nullable = false)
    String passwordHash;

    @Column(name = "full_name")
    String fullName;

    @Column(nullable = false)
    String role;

    @Column(nullable = false)
    String status;

    String phone;

    @Column(name = "job_title")
    String jobTitle;

    @Column(name = "must_change_password", nullable = false)
    boolean mustChangePassword;

    @Column(name = "credentials_reset_at")
    Instant credentialsResetAt;

    static UserEntity fromDomain(User user, String passwordHash) {
        var entity = new UserEntity();
        entity.email = user.email();
        entity.passwordHash = passwordHash;
        entity.fullName = user.fullName();
        entity.role = user.role().name();
        entity.status = user.status().name();
        entity.phone = user.phone();
        entity.jobTitle = user.jobTitle();
        return entity;
    }

    User toDomain() {
        return new User(id, email, fullName, Role.valueOf(role), UserStatus.valueOf(status), phone, jobTitle,
                mustChangePassword, credentialsResetAt);
    }

    UserCredentials toCredentials() {
        return new UserCredentials(toDomain(), passwordHash);
    }
}
