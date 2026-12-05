package com.spabila.persistence.postgres;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notification_outbox")
class NotificationOutboxEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    String type;

    @Column(name = "recipient_email", nullable = false)
    String recipientEmail;

    @Column(name = "recipient_name", nullable = false)
    String recipientName;

    @Column(nullable = false)
    String payload;

    @Column(nullable = false)
    String status;

    @Column(nullable = false)
    int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    Instant nextAttemptAt;

    @Column(name = "last_error")
    String lastError;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    @Column(name = "sent_at")
    Instant sentAt;
}
