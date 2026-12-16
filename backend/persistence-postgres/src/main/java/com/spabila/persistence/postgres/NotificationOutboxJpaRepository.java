package com.spabila.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

interface NotificationOutboxJpaRepository extends JpaRepository<NotificationOutboxEntity, Long> {

    /** {@code SKIP LOCKED}: dos procesos a la vez no toman los mismos avisos. Debe ir dentro de una transacción. */
    @Query(value = "SELECT * FROM notification_outbox WHERE status = 'PENDING' AND next_attempt_at <= :now "
            + "ORDER BY id LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<NotificationOutboxEntity> lockDue(Instant now, int limit);

    long countByStatusAndSentAtGreaterThanEqual(String status, Instant since);

    @Modifying
    @Query("delete from NotificationOutboxEntity n where n.status = 'SENT' and n.sentAt < :before")
    int deleteSentBefore(Instant before);
}
