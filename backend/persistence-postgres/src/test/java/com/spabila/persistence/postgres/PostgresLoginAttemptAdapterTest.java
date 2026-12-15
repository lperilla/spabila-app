package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.LockFilter;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.SortField;
import java.time.Duration;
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

    private static LoginAttemptSearchCriteria criteria(String email, String text, LockFilter lock, Integer min,
                                                       SortField sort, boolean desc, int page, int size) {
        return new LoginAttemptSearchCriteria(email, text, lock, min, null, null, sort, desc, page, size);
    }

    private static LoginAttemptSearchCriteria all(SortField sort, boolean desc, int page, int size) {
        return criteria(null, null, null, null, sort, desc, page, size);
    }

    private void seed() {
        loginAttempts.save(LoginAttempt.firstFailure("a_b@correo.es", T0));                       // 1 fallo
        var three = LoginAttempt.firstFailure("carlos@otro.org", T0.plusSeconds(10))
                .failedAt(T0.plusSeconds(11)).failedAt(T0.plusSeconds(12));                          // 3 fallos
        loginAttempts.save(three);
        var locked = LoginAttempt.firstFailure("bea@correo.es", T0.plusSeconds(20));
        for (int i = 1; i < LoginAttempt.MAX_FAILURES; i++) {
            locked = locked.failedAt(T0.plusSeconds(20 + i));
        }
        loginAttempts.save(locked);                                                                  // bloqueada
    }

    @Test
    void ordenaPorCadaCampoEnAmbosSentidos() {
        seed();
        var now = T0.plusSeconds(60);

        assertThat(loginAttempts.search(all(SortField.EMAIL, false, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("a_b@correo.es", "bea@correo.es", "carlos@otro.org");
        assertThat(loginAttempts.search(all(SortField.FAILURES, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("bea@correo.es", "carlos@otro.org", "a_b@correo.es");
        assertThat(loginAttempts.search(all(SortField.LAST_FAILURE, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("bea@correo.es", "carlos@otro.org", "a_b@correo.es");
        assertThat(loginAttempts.search(all(SortField.LAST_FAILURE, false, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("a_b@correo.es", "carlos@otro.org", "bea@correo.es");
    }

    @Test
    void paginaYCuentaElTotal() {
        seed();
        var now = T0.plusSeconds(60);

        var first = loginAttempts.search(all(SortField.EMAIL, false, 0, 2), now);
        var second = loginAttempts.search(all(SortField.EMAIL, false, 1, 2), now);

        assertThat(first.total()).isEqualTo(3);
        assertThat(first.items()).extracting(LoginAttempt::email).containsExactly("a_b@correo.es", "bea@correo.es");
        assertThat(second.items()).extracting(LoginAttempt::email).containsExactly("carlos@otro.org");
        assertThat(second.page()).isEqualTo(1);
    }

    @Test
    void filtraPorTextoCorreoExactoBloqueoYMinimoDeFallos() {
        seed();
        var now = T0.plusSeconds(60);

        assertThat(loginAttempts.search(criteria(null, "CORREO.es", null, null, null, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactlyInAnyOrder("a_b@correo.es", "bea@correo.es");
        // El guion bajo es literal, no un comodín de LIKE.
        assertThat(loginAttempts.search(criteria(null, "a_b", null, null, null, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("a_b@correo.es");
        assertThat(loginAttempts.search(criteria(null, "a%", null, null, null, true, 0, 10), now).total()).isZero();
        assertThat(loginAttempts.search(criteria("bea@correo.es", null, null, null, null, true, 0, 10), now).total())
                .isEqualTo(1);
        assertThat(loginAttempts.search(criteria(null, null, LockFilter.LOCKED, null, null, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactly("bea@correo.es");
        assertThat(loginAttempts.search(criteria(null, null, LockFilter.NOT_LOCKED, null, null, true, 0, 10), now).total())
                .isEqualTo(2);
        assertThat(loginAttempts.search(criteria(null, null, null, 3, null, true, 0, 10), now).items())
                .extracting(LoginAttempt::email).containsExactlyInAnyOrder("carlos@otro.org", "bea@correo.es");
        // Una vez pasado el bloqueo, ya no cuenta como bloqueada.
        var later = T0.plus(Duration.ofHours(1));
        assertThat(loginAttempts.search(criteria(null, null, LockFilter.LOCKED, null, null, true, 0, 10), later).total())
                .isZero();
    }

    @Test
    void filtraPorRangoDelUltimoFallo() {
        seed();
        var c = new LoginAttemptSearchCriteria(null, null, null, null, T0.plusSeconds(10), T0.plusSeconds(20), null,
                true, 0, 10);

        assertThat(loginAttempts.search(c, T0.plusSeconds(60)).items()).extracting(LoginAttempt::email)
                .containsExactly("carlos@otro.org");
    }

    @Test
    void borraSoloLoQueCumpleLosFiltrosYDevuelveCuantos() {
        seed();
        var now = T0.plusSeconds(60);

        assertThat(loginAttempts.deleteMatching(criteria("a_b@correo.es", null, null, null, null, true, 0, 1), now))
                .isEqualTo(1);
        assertThat(loginAttempts.find("a_b@correo.es")).isEmpty();
        assertThat(loginAttempts.deleteMatching(criteria(null, null, LockFilter.LOCKED, null, null, true, 0, 1), now))
                .isEqualTo(1);
        assertThat(loginAttempts.find("bea@correo.es")).isEmpty();
        assertThat(loginAttempts.find("carlos@otro.org")).isPresent();

        // Sin filtros se borra todo, sin importar la página.
        assertThat(loginAttempts.deleteMatching(LoginAttemptSearchCriteria.everything(), now)).isEqualTo(1);
        assertThat(loginAttempts.search(all(SortField.EMAIL, false, 0, 10), now).total()).isZero();
    }
}
