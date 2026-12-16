package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PostgresNotificationPreferencesAdapter implements NotificationPreferencesPort {

    private final NotificationPreferencesJpaRepository jpa;

    PostgresNotificationPreferencesAdapter(NotificationPreferencesJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationPreferences find(long userId) {
        return jpa.findById(userId).map(NotificationPreferencesEntity::toDomain)
                .orElse(NotificationPreferences.DEFAULTS);
    }

    @Override
    @Transactional
    public void save(long userId, NotificationPreferences preferences) {
        jpa.save(NotificationPreferencesEntity.fromDomain(userId, preferences));
    }
}
