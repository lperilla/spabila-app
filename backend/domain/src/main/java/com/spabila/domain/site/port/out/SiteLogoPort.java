package com.spabila.domain.site.port.out;

import com.spabila.domain.site.model.SiteLogo;

import java.time.Instant;
import java.util.Optional;

public interface SiteLogoPort {

    Optional<SiteLogo> find();

    /** Solo la fecha de cambio, sin leer la imagen. */
    Optional<Instant> findUpdatedAt();

    /** Crea o reemplaza el logo. */
    void save(SiteLogo logo);

    void delete();
}
