package com.spabila.persistence.postgres;

import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Repository
class PostgresNotificationOutboxAdapter implements NotificationOutboxPort {

    private static final int MAX_ERROR = 500;

    private final NotificationOutboxJpaRepository jpa;

    PostgresNotificationOutboxAdapter(NotificationOutboxJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public List<Pending> claimDue(Instant now, int limit, Duration lease) {
        var due = jpa.lockDue(now, limit);
        // Se reservan: hasta que se confirme el envío no vuelven a estar disponibles para otro proceso.
        due.forEach(e -> e.nextAttemptAt = now.plus(lease));
        jpa.saveAll(due);
        return due.stream()
                .map(e -> new Pending(e.id, e.attempts, NotificationPayload.fromJson(
                        NotificationType.valueOf(e.type), e.recipientEmail, e.recipientName, e.payload)))
                .toList();
    }

    @Override
    @Transactional
    public void markSent(long id, Instant now) {
        jpa.findById(id).ifPresent(e -> {
            e.status = "SENT";
            e.sentAt = now;
            e.lastError = null;
            jpa.save(e);
        });
    }

    @Override
    @Transactional
    public void markFailed(long id, int attempts, Instant nextAttempt, String error) {
        jpa.findById(id).ifPresent(e -> {
            e.attempts = attempts;
            e.status = nextAttempt == null ? "FAILED" : "PENDING";
            if (nextAttempt != null) {
                e.nextAttemptAt = nextAttempt;
            }
            e.lastError = error == null ? null : error.substring(0, Math.min(error.length(), MAX_ERROR));
            jpa.save(e);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public long countSentSince(Instant since) {
        return jpa.countByStatusAndSentAtGreaterThanEqual("SENT", since);
    }

    @Override
    @Transactional
    public int purgeSentBefore(Instant before) {
        return jpa.deleteSentBefore(before);
    }
}
