package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PostgresNotificationSettingsAdapter implements NotificationSettingsPort {

    private final NotificationSettingsJpaRepository jpa;

    PostgresNotificationSettingsAdapter(NotificationSettingsJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationSettings find() {
        return jpa.findById(NotificationSettingsEntity.ID).map(NotificationSettingsEntity::toDomain)
                .orElse(NotificationSettings.DEFAULTS);
    }

    @Override
    @Transactional
    public void save(NotificationSettings settings) {
        jpa.save(NotificationSettingsEntity.fromDomain(settings));
    }
}
