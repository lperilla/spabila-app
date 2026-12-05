package com.spabila.domain.site.port.out;

import java.util.Optional;

public interface SitePort {

    Optional<String> findName();

    /** Guarda el nombre; {@code null} lo quita. */
    void saveName(String name);
}
