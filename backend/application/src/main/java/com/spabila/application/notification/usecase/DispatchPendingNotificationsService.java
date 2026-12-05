package com.spabila.application.notification.usecase;

import com.spabila.domain.notification.command.DispatchPendingNotificationsCommand;
import com.spabila.domain.notification.port.in.DispatchPendingNotificationsUseCase;
import com.spabila.domain.notification.port.out.EmailSenderPort;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Envía lo que hay en la bandeja de salida. Si un envío falla se reintenta con espera creciente (1, 5, 30 y 120 minutos)
 * y a los 5 intentos se da por fallido. Un fallo de correo nunca afecta a la operación que lo originó.
 */
public class DispatchPendingNotificationsService implements DispatchPendingNotificationsUseCase {

    static final int MAX_ATTEMPTS = 5;
    static final List<Duration> BACKOFF = List.of(
            Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(30), Duration.ofMinutes(120));
    static final Duration LEASE = Duration.ofMinutes(10);
    /** Lo enviado se conserva este tiempo (igual que las copias de seguridad) y después se borra. */
    static final Duration RETENTION = Duration.ofDays(14);

    private final NotificationOutboxPort outbox;
    private final EmailSenderPort sender;
    private final Clock clock;

    public DispatchPendingNotificationsService(NotificationOutboxPort outbox, EmailSenderPort sender, Clock clock) {
        this.outbox = outbox;
        this.sender = sender;
        this.clock = clock;
    }

    @Override
    public int execute(DispatchPendingNotificationsCommand command) {
        if (!sender.isConfigured()) {
            return 0;
        }
        Instant now = clock.instant();
        outbox.purgeSentBefore(now.minus(RETENTION));

        int sent = 0;
        for (var pending : outbox.claimDue(now, command.batchSize(), LEASE)) {
            try {
                sender.send(pending.notification());
                outbox.markSent(pending.id(), clock.instant());
                sent++;
            } catch (RuntimeException e) {
                int attempts = pending.attempts() + 1;
                Instant next = attempts >= MAX_ATTEMPTS ? null : now.plus(BACKOFF.get(attempts - 1));
                outbox.markFailed(pending.id(), attempts, next, e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
        return sent;
    }
}
