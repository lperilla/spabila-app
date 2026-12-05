package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

@RequiresPostgres
class PostgresUserAdapterTest extends PostgresTestSupport {

    @Test
    void creaYBuscaPorCorreoSinDistinguirMayusculas() {
        User created = newUser("Ana@Example.com");

        assertThat(created.id()).isNotNull();
        assertThat(users.existsByEmail("ana@example.com")).isTrue();
        var credentials = users.findCredentialsByEmail("ANA@EXAMPLE.COM").orElseThrow();
        assertThat(credentials.passwordHash()).isEqualTo("hash");
        assertThat(credentials.user().id()).isEqualTo(created.id());
    }

    @Test
    void unCorreoRepetidoDaEmailTaken() {
        newUser("ana@example.com");

        assertThatThrownBy(() -> newUser("ana@example.com"))
                .isInstanceOfSatisfying(RuleViolationException.class,
                        e -> assertThat(e.code()).isEqualTo("EMAIL_TAKEN"));
    }

    @Test
    void saveActualizaNombreRolYEstado() {
        User created = newUser("ana@example.com");

        users.save(new User(created.id(), created.email(), "Ana Nueva", Role.ADMIN, UserStatus.BLOCKED));

        User reloaded = users.findById(created.id()).orElseThrow();
        assertThat(reloaded.fullName()).isEqualTo("Ana Nueva");
        assertThat(reloaded.role()).isEqualTo(Role.ADMIN);
        assertThat(reloaded.status()).isEqualTo(UserStatus.BLOCKED);
    }

    @Test
    void listaPorEstadoYPorIds() {
        User active = newUser("a@example.com");
        User pending = users.create(new User(null, "p@example.com", "P", Role.USER, UserStatus.PENDING), "hash");

        assertThat(users.findAll(UserStatus.PENDING)).extracting(User::id).containsExactly(pending.id());
        assertThat(users.findAllByIds(List.of(active.id(), pending.id()))).hasSize(2);
        assertThat(users.findById(9999)).isEmpty();
        assertThat(users.existsByEmail("nadie@example.com")).isFalse();
    }
}
