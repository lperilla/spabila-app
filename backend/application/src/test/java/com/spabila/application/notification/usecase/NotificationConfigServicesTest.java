package com.spabila.application.notification.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spabila.domain.notification.command.UpdateNotificationPreferencesCommand;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationUsage;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class NotificationConfigServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    @Test
    void laPersonaGuardaYLeeSusPreferencias() {
        var port = mock(NotificationPreferencesPort.class);
        var prefs = new NotificationPreferences(true, false, true, false);
        when(port.find(7L)).thenReturn(prefs);

        assertEquals(prefs, new UpdateNotificationPreferencesService(port)
                .execute(new UpdateNotificationPreferencesCommand(7L, prefs)));
        verify(port).save(7L, prefs);
        assertEquals(prefs, new GetNotificationPreferencesService(port).execute(7L));
    }

    @Test
    void elSuperadministradorGuardaYLeeLosAjustes() {
        var port = mock(NotificationSettingsPort.class);
        var settings = new NotificationSettings(true, false, true);
        when(port.find()).thenReturn(settings);

        assertEquals(settings, new UpdateNotificationSettingsService(port).execute(settings));
        verify(port).save(settings);
        assertEquals(settings, new GetNotificationSettingsService(port).execute());
    }

    @Test
    void elUsoCuentaLasUltimas24HorasYLosUltimos14Dias() {
        var outbox = mock(NotificationOutboxPort.class);
        when(outbox.countSentSince(NOW.minusSeconds(24 * 3600))).thenReturn(4L);
        when(outbox.countSentSince(NOW.minusSeconds(14 * 24 * 3600))).thenReturn(52L);

        var usage = new GetNotificationUsageService(outbox, Clock.fixed(NOW, ZoneOffset.UTC)).execute();

        assertEquals(new NotificationUsage(4, 52), usage);
    }
}
