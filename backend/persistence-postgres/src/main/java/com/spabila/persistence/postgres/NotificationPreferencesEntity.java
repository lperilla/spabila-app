package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.NotificationPreferences;
import jakarta.persistence.*;

@Entity
@Table(name = "user_notification_preferences")
class NotificationPreferencesEntity {

    @Id
    @Column(name = "user_id")
    Long userId;

    @Column(name = "notify_own_actions", nullable = false)
    boolean notifyOwnActions;

    @Column(name = "notify_bookings", nullable = false)
    boolean notifyBookings;

    @Column(name = "attach_invite", nullable = false)
    boolean attachInvite;

    @Column(name = "notify_admin_alerts", nullable = false)
    boolean notifyAdminAlerts;

    static NotificationPreferencesEntity fromDomain(long userId, NotificationPreferences preferences) {
        var entity = new NotificationPreferencesEntity();
        entity.userId = userId;
        entity.notifyOwnActions = preferences.notifyOwnActions();
        entity.notifyBookings = preferences.notifyBookings();
        entity.attachInvite = preferences.attachInvite();
        entity.notifyAdminAlerts = preferences.notifyAdminAlerts();
        return entity;
    }

    NotificationPreferences toDomain() {
        return new NotificationPreferences(notifyOwnActions, notifyBookings, attachInvite, notifyAdminAlerts);
    }
}
