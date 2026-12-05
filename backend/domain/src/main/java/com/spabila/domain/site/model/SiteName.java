package com.spabila.domain.site.model;

import com.spabila.domain.shared.error.RuleViolationException;

/** Nombre de la compañía del sitio: sin espacios sobrantes y de hasta 100 caracteres. */
public final class SiteName {

    public static final int MAX_LENGTH = 100;

    private SiteName() {
    }

    /**
     * @return el nombre recortado, o {@code null} si viene vacío (el sitio queda sin nombre)
     * @throws RuleViolationException INVALID_SITE_NAME si pasa de 100 caracteres
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String name = raw.strip();
        if (name.length() > MAX_LENGTH) {
            throw new RuleViolationException("INVALID_SITE_NAME", "El nombre no puede pasar de 100 caracteres");
        }
        return name;
    }
}
