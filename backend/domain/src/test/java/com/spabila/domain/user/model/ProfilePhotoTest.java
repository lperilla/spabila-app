package com.spabila.domain.user.model;

import com.spabila.domain.shared.error.RuleViolationException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProfilePhotoTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    private static String code(byte[] data) {
        return assertThrows(RuleViolationException.class, () -> ProfilePhoto.of(data, NOW)).code();
    }

    @Test
    void detectsTypeFromContent() {
        assertEquals("image/jpeg", ProfilePhoto.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}, NOW).contentType());
        assertEquals("image/png", ProfilePhoto.of(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, NOW).contentType());
        assertEquals("image/webp", ProfilePhoto.of("RIFF....WEBPVP8 ".getBytes(), NOW).contentType());
    }

    @Test
    void rejectsEmptyOrUnknownContent() {
        assertEquals("INVALID_PHOTO", code(new byte[0]));
        assertEquals("INVALID_PHOTO", code("<svg onload=alert(1)>".getBytes()));
        assertEquals("INVALID_PHOTO", code("GIF89a....".getBytes()));
    }

    @Test
    void rejectsTooLargeImages() {
        byte[] big = new byte[ProfilePhoto.MAX_BYTES + 1];
        big[0] = (byte) 0xFF; big[1] = (byte) 0xD8; big[2] = (byte) 0xFF;
        assertEquals("PHOTO_TOO_LARGE", code(big));
    }

    @Test
    void keepsADefensiveCopyAndComparesByContent() {
        byte[] raw = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
        ProfilePhoto photo = ProfilePhoto.of(raw, NOW);
        raw[3] = 9;
        assertEquals(1, photo.data()[3]);
        assertEquals(ProfilePhoto.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1}, NOW), photo);
    }
}
