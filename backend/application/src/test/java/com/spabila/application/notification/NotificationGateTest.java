package com.spabila.application.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import com.spabila.domain.notification.service.NotificationPolicy;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationGateTest {

    private final NotificationPort notifications = mock(NotificationPort.class);
    private final NotificationSettingsPort settings = mock(NotificationSettingsPort.class);
    private final NotificationPreferencesPort preferences = mock(NotificationPreferencesPort.class);
    private final NotificationGate gate =
            new NotificationGate(notifications, settings, preferences, new NotificationPolicy());
    private final User ana = new User(1L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);

    private static Notification of(NotificationType type) {
        return new Notification(type, "ana@a.es", "Ana", Map.of(), null);
    }

    private void given(NotificationSettings s, NotificationPreferences p) {
        when(settings.find()).thenReturn(s);
        when(preferences.find(1L)).thenReturn(p);
    }

    @Test
    void sinPreferenciasGuardadasLoQueUnoHaceASiMismoNoSeEncola() {
        given(NotificationSettings.DEFAULTS, NotificationPreferences.DEFAULTS);
        gate.enqueue(ana, true, of(NotificationType.BOOKING_CREATED));
        verify(notifications, never()).enqueue(any());
    }

    @Test
    void loQueHaceOtraPersonaSiSeEncola() {
        given(NotificationSettings.DEFAULTS, NotificationPreferences.DEFAULTS);
        var notice = of(NotificationType.BOOKING_CANCELLED);
        gate.enqueue(ana, false, notice);
        verify(notifications).enqueue(notice);
    }

    @Test
    void conElInterruptorGeneralApagadoNoSeEncolaNada() {
        given(new NotificationSettings(false, true, true), new NotificationPreferences(true, true, true, true));
        gate.enqueue(ana, false, of(NotificationType.ACCOUNT_APPROVED));
        verify(notifications, never()).enqueue(any());
    }

    @Test
    void losAvisosDeSeguridadSeEncolanAunqueLaPersonaLoSilencieTodo() {
        given(NotificationSettings.DEFAULTS, new NotificationPreferences(false, false, false, false));
        var notice = of(NotificationType.PASSWORD_CHANGED);
        gate.enqueue(ana, true, notice);
        verify(notifications).enqueue(notice);
    }
}
