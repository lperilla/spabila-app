package com.spabila.domain.site.model;

import com.spabila.domain.shared.error.RuleViolationException;

import java.time.Instant;
import java.util.Arrays;

/** Logo del sitio ya validado: tipo detectado por su contenido (no por lo que diga el cliente) y tamaño acotado. */
public record SiteLogo(String contentType, byte[] data, Instant updatedAt) {

    public static final int MAX_BYTES = 512 * 1024;

    public SiteLogo {
        data = data.clone();
    }

    /** @throws RuleViolationException INVALID_LOGO si no es JPEG, PNG o WebP; LOGO_TOO_LARGE si pasa de 512 KB */
    public static SiteLogo of(byte[] data, Instant now) {
        if (data == null || data.length == 0) {
            throw new RuleViolationException("INVALID_LOGO", "La imagen está vacía");
        }
        if (data.length > MAX_BYTES) {
            throw new RuleViolationException("LOGO_TOO_LARGE", "La imagen supera los 512 KB");
        }
        return new SiteLogo(detect(data), data, now);
    }

    @Override
    public byte[] data() {
        return data.clone();
    }

    /** Los records comparan arrays por referencia: se comparan por contenido. */
    @Override
    public boolean equals(Object other) {
        return other instanceof SiteLogo l && contentType.equals(l.contentType)
                && Arrays.equals(data, l.data) && updatedAt.equals(l.updatedAt);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * contentType.hashCode() + Arrays.hashCode(data)) + updatedAt.hashCode();
    }

    @Override
    public String toString() {
        return "SiteLogo[" + contentType + ", " + data.length + " bytes]";
    }

    private static String detect(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        throw new RuleViolationException("INVALID_LOGO", "El logo debe ser JPEG, PNG o WebP");
    }
}
