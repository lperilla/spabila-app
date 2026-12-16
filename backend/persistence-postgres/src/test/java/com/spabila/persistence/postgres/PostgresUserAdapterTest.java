package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import java.time.Instant;
import java.util.List;
import com.spabila.domain.user.model.ProfilePhoto;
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

    @Test
    void guardaTelefonoYCargoYLosLee() {
        User created = newUser("ana@example.com");

        users.save(created.withProfile("Ana", "600 111 222", "Coordinadora"));

        User read = users.findById(created.id()).orElseThrow();
        assertThat(read.phone()).isEqualTo("600 111 222");
        assertThat(read.jobTitle()).isEqualTo("Coordinadora");
    }

    @Test
    void cambiaElHashSinTocarLosDatos() {
        User created = newUser("ana@example.com");

        users.updatePasswordHash(created.id(), "otro-hash", Instant.parse("2026-12-07T10:00:00Z"));

        var credentials = users.findCredentialsByEmail("ana@example.com").orElseThrow();
        assertThat(credentials.passwordHash()).isEqualTo("otro-hash");
        assertThat(credentials.user().fullName()).isEqualTo(created.fullName());
    }

    @Test
    void restablecerMarcaLaContrasenaTemporalYCambiarlaLaQuita() {
        User created = newUser("ana@example.com");
        Instant at = Instant.parse("2026-12-06T10:00:00Z");

        users.resetPassword(created.id(), "temporal", at);

        User reset = users.findById(created.id()).orElseThrow();
        assertThat(reset.mustChangePassword()).isTrue();
        assertThat(reset.credentialsResetAt()).isEqualTo(at);
        assertThat(users.findCredentialsByEmail("ana@example.com").orElseThrow().passwordHash()).isEqualTo("temporal");

        Instant own = Instant.parse("2026-12-08T10:00:00Z");
        users.updatePasswordHash(created.id(), "propia", own);

        User changed = users.findById(created.id()).orElseThrow();
        assertThat(changed.mustChangePassword()).isFalse();
        // Cambiarla uno mismo también cierra las sesiones anteriores.
        assertThat(changed.credentialsResetAt()).isEqualTo(own);
    }

    @Test
    void borrarElUsuarioQuitaTambienLaFoto() {
        User created = newUser("ana@example.com");
        photos.save(created.id(), ProfilePhoto.of(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 2},
                Instant.parse("2026-12-05T10:00:00Z")));

        users.delete(created.id());

        assertThat(users.findById(created.id())).isEmpty();
        assertThat(photos.find(created.id())).isEmpty();
    }

    @Test
    void laFotoSeGuardaSeReemplazaYSeBorra() {
        User created = newUser("ana@example.com");
        long id = created.id();
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-06T10:00:00Z");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 2};

        assertThat(photos.find(id)).isEmpty();
        assertThat(photos.findUpdatedAt(id)).isEmpty();

        photos.save(id, ProfilePhoto.of(png, t1));
        assertThat(photos.find(id).orElseThrow().contentType()).isEqualTo("image/png");
        assertThat(photos.findUpdatedAt(id)).contains(t1);

        photos.save(id, ProfilePhoto.of(jpg, t2));
        assertThat(photos.find(id).orElseThrow()).isEqualTo(ProfilePhoto.of(jpg, t2));
        assertThat(photos.findUpdatedAt(id)).contains(t2);

        photos.delete(id);
        assertThat(photos.find(id)).isEmpty();
    }
}
