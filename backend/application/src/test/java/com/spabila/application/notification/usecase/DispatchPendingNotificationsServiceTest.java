package com.spabila.application.notification.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

import com.spabila.domain.notification.command.DispatchPendingNotificationsCommand;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.EmailSenderPort;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;
import com.spabila.domain.notification.port.out.NotificationOutboxPort.Pending;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DispatchPendingNotificationsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final DispatchPendingNotificationsCommand COMMAND = new DispatchPendingNotificationsCommand(20);

    private final NotificationOutboxPort outbox = mock(NotificationOutboxPort.class);
    private final EmailSenderPort sender = mock(EmailSenderPort.class);
    private final DispatchPendingNotificationsService service =
            new DispatchPendingNotificationsService(outbox, sender, Clock.fixed(NOW, ZoneOffset.UTC));

    private static Pending pending(long id, int attempts) {
        return new Pending(id, attempts, new Notification(NotificationType.PASSWORD_CHANGED, "ana@a.es", "Ana", Map.of(), null));
    }

    @BeforeEach
    void configured() {
        when(sender.isConfigured()).thenReturn(true);
    }

    @Test
    void sendsAndMarksEachNotice() {
        when(outbox.claimDue(eq(NOW), eq(20), any())).thenReturn(List.of(pending(1, 0), pending(2, 0)));

        assertEquals(2, service.execute(COMMAND));

        verify(sender, times(2)).send(any());
        verify(outbox).markSent(1, NOW);
        verify(outbox).markSent(2, NOW);
        verify(outbox, never()).markFailed(anyLong(), anyInt(), any(), anyString());
    }

    @Test
    void aFailureIsRescheduledWithGrowingWaitAndDoesNotStopTheRest() {
        when(outbox.claimDue(any(), anyInt(), any())).thenReturn(List.of(pending(1, 0), pending(2, 0)));
        doThrow(new IllegalStateException("SMTP caído")).doNothing().when(sender).send(any());

        assertEquals(1, service.execute(COMMAND));

        verify(outbox).markFailed(1, 1, NOW.plus(Duration.ofMinutes(1)), "IllegalStateException: SMTP caído");
        verify(outbox).markSent(2, NOW);
    }

    @Test
    void theWaitGrowsWithEachAttempt() {
        when(outbox.claimDue(any(), anyInt(), any()))
                .thenReturn(List.of(pending(1, 1), pending(2, 2), pending(3, 3)));
        doThrow(new IllegalStateException("x")).when(sender).send(any());

        service.execute(COMMAND);

        verify(outbox).markFailed(eq(1L), eq(2), eq(NOW.plus(Duration.ofMinutes(5))), anyString());
        verify(outbox).markFailed(eq(2L), eq(3), eq(NOW.plus(Duration.ofMinutes(30))), anyString());
        verify(outbox).markFailed(eq(3L), eq(4), eq(NOW.plus(Duration.ofMinutes(120))), anyString());
    }

    @Test
    void afterFiveAttemptsItGivesUp() {
        when(outbox.claimDue(any(), anyInt(), any())).thenReturn(List.of(pending(1, 4)));
        doThrow(new IllegalStateException("x")).when(sender).send(any());

        service.execute(COMMAND);

        verify(outbox).markFailed(eq(1L), eq(5), isNull(), anyString());
    }

    @Test
    void withoutAMailServerNothingIsTouched() {
        when(sender.isConfigured()).thenReturn(false);

        assertEquals(0, service.execute(COMMAND));

        verifyNoInteractions(outbox);
        verify(sender, never()).send(any());
    }

    @Test
    void sentNoticesOlderThanTheRetentionArePurged() {
        when(outbox.claimDue(any(), anyInt(), any())).thenReturn(List.of());

        service.execute(COMMAND);

        verify(outbox).purgeSentBefore(NOW.minus(Duration.ofDays(14)));
    }
}
