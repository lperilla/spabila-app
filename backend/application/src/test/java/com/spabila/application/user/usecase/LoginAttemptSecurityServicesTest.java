package com.spabila.application.user.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoginAttemptSecurityServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final LoginAttemptPort attempts = mock(LoginAttemptPort.class);
    private final LoginAttemptSearchCriteria criteria = LoginAttemptSearchCriteria.everything();

    @Test
    void laBusquedaMarcaQueIntentosSiguenBloqueados() {
        var locked = new LoginAttempt("ana@correo.es", LoginAttempt.MAX_FAILURES, NOW.minusSeconds(60),
                NOW.plus(Duration.ofMinutes(10)));
        var expired = new LoginAttempt("luis@correo.es", LoginAttempt.MAX_FAILURES, NOW.minus(Duration.ofMinutes(30)),
                NOW.minus(Duration.ofMinutes(15)));
        var few = LoginAttempt.firstFailure("eva@correo.es", NOW.minusSeconds(5));
        when(attempts.search(criteria, NOW)).thenReturn(new PageResult<>(List.of(few, locked, expired), 0, 20, 3));

        var result = new SearchLoginAttemptsService(attempts, CLOCK).execute(criteria);

        assertEquals(3, result.total());
        assertEquals(List.of("eva@correo.es", "ana@correo.es", "luis@correo.es"),
                result.items().stream().map(s -> s.email()).toList());
        assertFalse(result.items().get(0).locked());
        assertTrue(result.items().get(1).locked());
        assertFalse(result.items().get(2).locked());
    }

    @Test
    void borrarDevuelveCuantosRegistrosSeBorraron() {
        when(attempts.deleteMatching(criteria, NOW)).thenReturn(7);

        assertEquals(7, new DeleteLoginAttemptsService(attempts, CLOCK).execute(criteria));
        verify(attempts).deleteMatching(criteria, NOW);
    }
}
