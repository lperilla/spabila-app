package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.NotificationSettings;
import jakarta.persistence.*;

@Entity
@Table(name = "notification_settings")
class NotificationSettingsEntity {

    /** Siempre 1: los ajustes son únicos mientras la aplicación sea single-tenant. */
    static final short ID = 1;

    @Id
    Short id = ID;

    @Column(name = "emails_enabled", nullable = false)
    boolean emailsEnabled = true;

    @Column(name = "bookings_enabled", nullable = false)
    boolean bookingsEnabled = true;

    @Column(name = "admin_alerts_enabled", nullable = false)
    boolean adminAlertsEnabled = true;

    static NotificationSettingsEntity fromDomain(NotificationSettings settings) {
        var entity = new NotificationSettingsEntity();
        entity.emailsEnabled = settings.emailsEnabled();
        entity.bookingsEnabled = settings.bookingsEnabled();
        entity.adminAlertsEnabled = settings.adminAlertsEnabled();
        return entity;
    }

    NotificationSettings toDomain() {
        return new NotificationSettings(emailsEnabled, bookingsEnabled, adminAlertsEnabled);
    }
}
