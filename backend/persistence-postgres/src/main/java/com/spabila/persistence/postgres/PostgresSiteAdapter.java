package com.spabila.persistence.postgres;

import com.spabila.domain.site.port.out.SitePort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
class PostgresSiteAdapter implements SitePort {

    private final SiteJpaRepository jpa;

    PostgresSiteAdapter(SiteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<String> findName() {
        return jpa.findById(SiteEntity.ID).map(entity -> entity.name);
    }

    @Override
    @Transactional
    public void saveName(String name) {
        var entity = jpa.findById(SiteEntity.ID).orElseGet(SiteEntity::new);
        entity.name = name;
        jpa.save(entity);
    }
}
