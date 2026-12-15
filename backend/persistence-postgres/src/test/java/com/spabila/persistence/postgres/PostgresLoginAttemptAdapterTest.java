package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import com.spabila.domain.user.model.LoginAttempt;
import java.time.Instant;
import org.junit.jupiter.api.Test;

@RequiresPostgres
class PostgresLoginAttemptAdapterTest extends PostgresTestSupport {

    private static final Instant T0 = Instant.parse("2026-12-15T10:00:00Z");

    @Test
    void guardaActualizaYOlvidaLosIntentosDeUnCorreo() {
        assertThat(loginAttempts.find("ana@correo.es")).isEmpty();

        var first = LoginAttempt.firstFailure("ana@correo.es", T0);
        loginAttempts.save(first);
        assertThat(loginAttempts.find("ana@correo.es")).contains(first);

        var second = first.failedAt(T0.plusSeconds(5));
        loginAttempts.save(second);
        assertThat(loginAttempts.find("ana@correo.es")).contains(second);

        loginAttempts.clear("ana@correo.es");
        assertThat(loginAttempts.find("ana@correo.es")).isEmpty();
        loginAttempts.clear("ana@correo.es");
    }

    @Test
    void conservaElInstanteDeBloqueo() {
        var attempt = LoginAttempt.firstFailure("ana@correo.es", T0);
        for (int i = 1; i < LoginAttempt.MAX_FAILURES; i++) {
            attempt = attempt.failedAt(T0.plusSeconds(i));
        }
        loginAttempts.save(attempt);

        var stored = loginAttempts.find("ana@correo.es").orElseThrow();
        assertThat(stored.failures()).isEqualTo(LoginAttempt.MAX_FAILURES);
        assertThat(stored.lockedUntil()).isEqualTo(attempt.lockedUntil()).isNotNull();
    }

    @Test
    void purgaSoloLosRegistrosAnterioresAlLimite() {
        loginAttempts.save(LoginAttempt.firstFailure("vieja@correo.es", T0));
        loginAttempts.save(LoginAttempt.firstFailure("reciente@correo.es", T0.plusSeconds(3600)));

        loginAttempts.deleteLastFailureBefore(T0.plusSeconds(60));

        assertThat(loginAttempts.find("vieja@correo.es")).isEmpty();
        assertThat(loginAttempts.find("reciente@correo.es")).isPresent();
    }
}
