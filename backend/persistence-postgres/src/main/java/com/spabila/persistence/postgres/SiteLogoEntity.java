package com.spabila.persistence.postgres;

import com.spabila.domain.site.model.SiteLogo;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "site_logo")
class SiteLogoEntity {

    /** Siempre 1: el sitio es único mientras la aplicación sea single-tenant. */
    static final short ID = 1;

    @Id
    Short id = ID;

    @Column(name = "content_type", nullable = false)
    String contentType;

    @Column(nullable = false)
    byte[] data;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    void apply(SiteLogo logo) {
        contentType = logo.contentType();
        data = logo.data();
        updatedAt = logo.updatedAt();
    }

    SiteLogo toDomain() {
        return new SiteLogo(contentType, data, updatedAt);
    }
}
