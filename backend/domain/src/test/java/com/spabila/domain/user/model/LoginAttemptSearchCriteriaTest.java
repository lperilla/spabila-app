package com.spabila.domain.user.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.LockFilter;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.SortField;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginAttemptSearchCriteriaTest {

    private static final Instant T = Instant.parse("2026-12-15T10:00:00Z");

    private static LoginAttemptSearchCriteria with(String email, String text, Integer min, Instant from, Instant to,
                                                   int page, int size) {
        return new LoginAttemptSearchCriteria(email, text, null, min, from, to, null, true, page, size);
    }

    @Test
    void normalizaTextosYAplicaValoresPorDefecto() {
        var c = with("  Ana@Correo.ES ", "  CORREO ", null, null, null, 0, 20);
        assertEquals("ana@correo.es", c.email());
        assertEquals("correo", c.text());
        assertEquals(LockFilter.ALL, c.lock());
        assertEquals(SortField.LAST_FAILURE, c.sortBy());
        assertNull(with(" ", "", null, null, null, 0, 20).email());
        assertNull(with(" ", "", null, null, null, 0, 20).text());
    }

    @Test
    void rechazaPaginasYRangosInvalidos() {
        assertThrows(RuleViolationException.class, () -> with(null, null, null, null, null, -1, 20));
        assertThrows(RuleViolationException.class, () -> with(null, null, null, null, null, 0, 0));
        assertThrows(RuleViolationException.class,
                () -> with(null, null, null, null, null, 0, LoginAttemptSearchCriteria.MAX_SIZE + 1));
        assertThrows(RuleViolationException.class, () -> with(null, null, 0, null, null, 0, 20));
        assertThrows(RuleViolationException.class, () -> with(null, null, null, T, T, 0, 20));
        assertThrows(RuleViolationException.class, () -> with(null, "a".repeat(101), null, null, null, 0, 20));
    }

    @Test
    void elCodigoDeErrorEsInvalidSearch() {
        assertEquals("INVALID_SEARCH", assertThrows(RuleViolationException.class,
                () -> with(null, null, null, null, null, -1, 20)).code());
    }
}
