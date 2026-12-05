package com.spabila.domain.site.model;

import com.spabila.domain.shared.error.RuleViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SiteNameTest {

    @Test
    void trimsTheName() {
        assertEquals("Acme S.L.", SiteName.normalize("  Acme S.L.  "));
    }

    @Test
    void blankOrNullMeansNoName() {
        assertNull(SiteName.normalize(null));
        assertNull(SiteName.normalize("   "));
    }

    @Test
    void acceptsExactlyTheMaximumLength() {
        assertEquals(100, SiteName.normalize("a".repeat(100)).length());
    }

    @Test
    void rejectsLongerNames() {
        var e = assertThrows(RuleViolationException.class, () -> SiteName.normalize("a".repeat(101)));
        assertEquals("INVALID_SITE_NAME", e.code());
    }
}
