package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.spabila.domain.notification.model.CalendarEvent;
import com.spabila.domain.notification.model.CalendarInvite;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@RequiresPostgres
class PostgresNotificationAdaptersTest extends PostgresTestSupport {

    private static final Instant NOW = Instant.parse("2030-01-01T10:00:00Z");

    @Autowired PostgresNotificationAdapter notifications;
    @Autowired PostgresNotificationOutboxAdapter outbox;
    @Autowired PostgresUnitOfWorkAdapter unitOfWork;
    @Autowired JdbcTemplate jdbc;

    private static Notification invite() {
        var event = new CalendarEvent("booking-1@spabila", 5, NOW.plusSeconds(3600), NOW.plusSeconds(7200),
                "Sala 1 · Templo", "Sala 1, Templo (Calle 1)", "Ensayo, con coma; y punto y coma");
        return new Notification(NotificationType.BOOKING_CREATED, "ana@a.es", "Ana",
                Map.of("timezone", "Europe/Madrid", "count", "1"), new CalendarInvite(CalendarInvite.Method.REQUEST, List.of(event)));
    }

    private static Notification plain() {
        return new Notification(NotificationType.PASSWORD_CHANGED, "pep@a.es", "Pep", Map.of(), null);
    }

    private int count(String status) {
        return jdbc.queryForObject("select count(*) from notification_outbox where status = ?", Integer.class, status);
    }

    @Test
    void anEnqueuedNoticeComesBackIdenticalWithItsInvite() {
        notifications.enqueue(invite());
        notifications.enqueue(plain());

        var due = outbox.claimDue(NOW, 10, Duration.ofMinutes(10));

        assertThat(due).hasSize(2);
        assertThat(due.get(0).notification()).isEqualTo(invite());
        assertThat(due.get(0).attempts()).isZero();
        assertThat(due.get(1).notification()).isEqualTo(plain());
        assertThat(due.get(1).notification().invite()).isNull();
    }

    @Test
    void aClaimedNoticeIsReservedUntilTheLeaseEnds() {
        notifications.enqueue(plain());

        assertThat(outbox.claimDue(NOW, 10, Duration.ofMinutes(10))).hasSize(1);
        assertThat(outbox.claimDue(NOW.plusSeconds(60), 10, Duration.ofMinutes(10))).isEmpty();
        assertThat(outbox.claimDue(NOW.plus(Duration.ofMinutes(11)), 10, Duration.ofMinutes(10))).hasSize(1);
    }

    @Test
    void theLimitAndTheOrderAreRespected() {
        notifications.enqueue(plain());
        notifications.enqueue(invite());
        notifications.enqueue(plain());

        var first = outbox.claimDue(NOW, 2, Duration.ofMinutes(10));
        assertThat(first).hasSize(2);
        assertThat(first.get(0).notification().type()).isEqualTo(NotificationType.PASSWORD_CHANGED);
        assertThat(outbox.claimDue(NOW, 2, Duration.ofMinutes(10))).hasSize(1);
    }

    @Test
    void twoConsumersNeverTakeTheSameNotice() {
        notifications.enqueue(plain());
        notifications.enqueue(plain());

        // El primer consumidor tiene los avisos bloqueados (su transacción sigue abierta) mientras el segundo pide.
        var other = unitOfWork.execute(() -> {
            var mine = outbox.claimDue(NOW, 10, Duration.ofMinutes(10));
            var theirs = CompletableFuture.supplyAsync(() -> outbox.claimDue(NOW, 10, Duration.ofMinutes(10))).join();
            assertThat(mine).hasSize(2);
            return theirs;
        });

        assertThat(other).isEmpty();
    }

    @Test
    void sentNoticesAreMarkedAndPurgedAfterTheirRetention() {
        notifications.enqueue(plain());
        long id = outbox.claimDue(NOW, 10, Duration.ofMinutes(10)).get(0).id();

        outbox.markSent(id, NOW);
        assertThat(count("SENT")).isEqualTo(1);

        assertThat(outbox.purgeSentBefore(NOW.minusSeconds(1))).isZero();
        assertThat(outbox.purgeSentBefore(NOW.plusSeconds(1))).isEqualTo(1);
        assertThat(count("SENT")).isZero();
    }

    @Test
    void aFailureIsRescheduledAndGivesUpWhenThereIsNoNextAttempt() {
        notifications.enqueue(plain());
        long id = outbox.claimDue(NOW, 10, Duration.ofMinutes(10)).get(0).id();

        outbox.markFailed(id, 1, NOW.plus(Duration.ofMinutes(5)), "SMTP caído");
        assertThat(outbox.claimDue(NOW.plusSeconds(60), 10, Duration.ofMinutes(10))).isEmpty();
        var retry = outbox.claimDue(NOW.plus(Duration.ofMinutes(6)), 10, Duration.ofMinutes(10));
        assertThat(retry).hasSize(1);
        assertThat(retry.get(0).attempts()).isEqualTo(1);

        outbox.markFailed(id, 5, null, "x".repeat(900));
        assertThat(count("FAILED")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select length(last_error) from notification_outbox", Integer.class)).isEqualTo(500);
        assertThat(outbox.claimDue(NOW.plus(Duration.ofDays(1)), 10, Duration.ofMinutes(10))).isEmpty();
    }

    @Test
    void theNoticeAndTheOperationAreSavedTogetherOrNotAtAll() {
        unitOfWork.execute(() -> {
            newUser("junto@example.com");
            notifications.enqueue(plain());
            return null;
        });
        assertThat(count("PENDING")).isEqualTo(1);
        assertThat(users.existsByEmail("junto@example.com")).isTrue();

        assertThatThrownBy(() -> unitOfWork.execute(() -> {
            newUser("deshecho@example.com");
            notifications.enqueue(plain());
            throw new IllegalStateException("la operación falla");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(count("PENDING")).isEqualTo(1);
        assertThat(users.existsByEmail("deshecho@example.com")).isFalse();
    }
}
