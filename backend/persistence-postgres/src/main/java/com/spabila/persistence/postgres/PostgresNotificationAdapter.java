package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.port.out.NotificationPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Deja el aviso en la bandeja de salida. Se une a la transacción de la operación que lo origina, si la hay. */
@Repository
class PostgresNotificationAdapter implements NotificationPort {

    private final NotificationOutboxJpaRepository jpa;
    private final Clock clock;

    PostgresNotificationAdapter(NotificationOutboxJpaRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void enqueue(Notification notification) {
        var entity = new NotificationOutboxEntity();
        entity.type = notification.type().name();
        entity.recipientEmail = notification.recipientEmail();
        entity.recipientName = notification.recipientName();
        entity.payload = NotificationPayload.toJson(notification);
        entity.status = "PENDING";
        entity.attempts = 0;
        entity.createdAt = clock.instant();
        entity.nextAttemptAt = entity.createdAt;
        jpa.save(entity);
    }
}
