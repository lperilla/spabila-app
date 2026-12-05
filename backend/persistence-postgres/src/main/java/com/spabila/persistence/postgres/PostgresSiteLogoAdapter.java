package com.spabila.persistence.postgres;

import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.out.SiteLogoPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
class PostgresSiteLogoAdapter implements SiteLogoPort {

    private final SiteLogoJpaRepository jpa;

    PostgresSiteLogoAdapter(SiteLogoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<SiteLogo> find() {
        return jpa.findById(SiteLogoEntity.ID).map(SiteLogoEntity::toDomain);
    }

    @Override
    public Optional<Instant> findUpdatedAt() {
        return jpa.findUpdatedAtById(SiteLogoEntity.ID);
    }

    @Override
    @Transactional
    public void save(SiteLogo logo) {
        var entity = jpa.findById(SiteLogoEntity.ID).orElseGet(SiteLogoEntity::new);
        entity.apply(logo);
        jpa.save(entity);
    }

    @Override
    @Transactional
    public void delete() {
        jpa.deleteById(SiteLogoEntity.ID);
    }
}
