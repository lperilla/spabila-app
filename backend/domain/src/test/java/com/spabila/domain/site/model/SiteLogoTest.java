package com.spabila.domain.site.model;

import com.spabila.domain.shared.error.RuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class SiteLogoTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    private static String code(byte[] data) {
        return assertThrows(RuleViolationException.class, () -> SiteLogo.of(data, NOW)).code();
    }

    @Test
    void detectsTypeFromContent() {
        assertEquals("image/jpeg", SiteLogo.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}, NOW).contentType());
        assertEquals("image/png", SiteLogo.of(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, NOW).contentType());
        assertEquals("image/webp", SiteLogo.of("RIFF....WEBPVP8 ".getBytes(), NOW).contentType());
    }

    @Test
    void rejectsEmptyUnknownOrScriptableContent() {
        assertEquals("INVALID_LOGO", code(new byte[0]));
        assertEquals("INVALID_LOGO", code("<svg onload=alert(1)>".getBytes()));
        assertEquals("INVALID_LOGO", code("GIF89a....".getBytes()));
    }

    @Test
    void rejectsTooLargeImages() {
        byte[] big = new byte[SiteLogo.MAX_BYTES + 1];
        big[0] = (byte) 0xFF; big[1] = (byte) 0xD8; big[2] = (byte) 0xFF;
        assertEquals("LOGO_TOO_LARGE", code(big));
    }

    @Test
    void keepsADefensiveCopyAndComparesByContent() {
        byte[] raw = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
        SiteLogo logo = SiteLogo.of(raw, NOW);
        raw[3] = 9;
        assertEquals(1, logo.data()[3]);
        assertEquals(SiteLogo.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1}, NOW), logo);
    }
}
