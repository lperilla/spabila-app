package com.spabila.domain.site.model;

import java.time.Instant;

/**
 * Identidad pública del sitio.
 *
 * @param name          nombre de la compañía; {@code null} si no se ha definido
 * @param logoUpdatedAt fecha del último cambio del logo; {@code null} si no hay logo
 */
public record SiteInfo(String name, Instant logoUpdatedAt) {

    public boolean hasLogo() {
        return logoUpdatedAt != null;
    }
}
