package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.model.NotificationType;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@RequiresPostgres
class PostgresNotificationConfigAdaptersTest extends PostgresTestSupport {

    @Autowired PostgresNotificationPreferencesAdapter preferences;
    @Autowired PostgresNotificationSettingsAdapter settings;
    @Autowired PostgresNotificationAdapter notifications;
    @Autowired PostgresNotificationOutboxAdapter outbox;

    @Test
    void sinNadaGuardadoValenLosValoresPorDefecto() {
        long userId = newUser("ana@a.es").id();
        assertThat(preferences.find(userId)).isEqualTo(NotificationPreferences.DEFAULTS);
        assertThat(settings.find()).isEqualTo(NotificationSettings.DEFAULTS);
    }

    @Test
    void laPreferenciaDeUnaPersonaHaceIdaYVueltaYSeSobrescribe() {
        long userId = newUser("ana@a.es").id();
        long other = newUser("pep@a.es").id();

        preferences.save(userId, new NotificationPreferences(true, false, false, false));
        assertThat(preferences.find(userId)).isEqualTo(new NotificationPreferences(true, false, false, false));
        assertThat(preferences.find(other)).isEqualTo(NotificationPreferences.DEFAULTS);

        preferences.save(userId, NotificationPreferences.DEFAULTS);
        assertThat(preferences.find(userId)).isEqualTo(NotificationPreferences.DEFAULTS);
    }

    @Test
    void losAjustesGlobalesHacenIdaYVuelta() {
        settings.save(new NotificationSettings(false, true, false));
        assertThat(settings.find()).isEqualTo(new NotificationSettings(false, true, false));
        settings.save(NotificationSettings.DEFAULTS);
        assertThat(settings.find()).isEqualTo(NotificationSettings.DEFAULTS);
    }

    @Test
    void elUsoCuentaSoloLoEnviadoDesdeUnInstante() {
        var now = Instant.parse("2030-01-01T10:00:00Z");
        for (int i = 0; i < 3; i++) {
            notifications.enqueue(new Notification(NotificationType.PASSWORD_CHANGED, "a@a.es", "A", Map.of(), null));
        }
        var pending = outbox.claimDue(Instant.parse("2100-01-01T00:00:00Z"), 10, java.time.Duration.ofMinutes(1));
        outbox.markSent(pending.get(0).id(), now);
        outbox.markSent(pending.get(1).id(), now.minusSeconds(3 * 24 * 3600));

        assertThat(outbox.countSentSince(now.minusSeconds(3600))).isEqualTo(1);
        assertThat(outbox.countSentSince(now.minusSeconds(14 * 24 * 3600))).isEqualTo(2);
    }

    @Test
    void borrarLaCuentaBorraSusPreferencias() {
        long userId = newUser("ana@a.es").id();
        preferences.save(userId, new NotificationPreferences(true, true, true, true));
        users.delete(userId);
        assertThat(preferences.find(userId)).isEqualTo(NotificationPreferences.DEFAULTS);
    }
}
