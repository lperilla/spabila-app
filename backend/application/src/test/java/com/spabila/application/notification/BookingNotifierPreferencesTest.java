package com.spabila.application.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spabila.domain.booking.model.Booking;
import com.spabila.domain.booking.model.BookingStatus;
import com.spabila.domain.location.model.Location;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.model.NotificationPreferences;
import com.spabila.domain.notification.model.NotificationSettings;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import com.spabila.domain.notification.service.NotificationFactory;
import com.spabila.domain.notification.service.NotificationPolicy;
import com.spabila.domain.shared.vo.TimeInterval;
import com.spabila.domain.space.model.Space;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Con las preferencias por defecto: el dueño no recibe aviso de lo suyo, pero sí de lo que cambia otra persona. */
class BookingNotifierPreferencesTest {

    private static final Instant NOW = Instant.parse("2030-01-01T10:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final NotificationPreferencesPort preferences = mock(NotificationPreferencesPort.class);
    private final User ana = new User(7L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);
    private final User admin = new User(1L, "ad@a.es", "Admin", Role.ADMIN, UserStatus.ACTIVE);
    private BookingNotifier notifier;
    private Booking booking;

    @BeforeEach
    void setUp() {
        SpacePort spaces = mock(SpacePort.class);
        LocationPort locations = mock(LocationPort.class);
        NotificationSettingsPort settings = mock(NotificationSettingsPort.class);
        when(settings.find()).thenReturn(NotificationSettings.DEFAULTS);
        when(preferences.find(7L)).thenReturn(NotificationPreferences.DEFAULTS);
        when(users.findById(7L)).thenReturn(Optional.of(ana));
        when(spaces.findById(3L)).thenReturn(Optional.of(new Space(3L, 1L, "Sala", null, 10, true, 30)));
        when(locations.findById(1L)).thenReturn(Optional.of(
                new Location(1L, "Templo", null, null, ZoneId.of("Europe/Madrid"), true)));
        var gate = new NotificationGate(notifications, settings, preferences, new NotificationPolicy());
        notifier = new BookingNotifier(users, spaces, locations, gate,
                new NotificationFactory(Clock.fixed(NOW, ZoneOffset.UTC)));
        booking = new Booking(5L, 7L, 3L, new TimeInterval(NOW.plusSeconds(3600), NOW.plusSeconds(7200)),
                BookingStatus.CONFIRMED, "Coro");
    }

    @Test
    void crearOCancelarLaPropiaReservaNoGeneraCorreoPorDefecto() {
        notifier.created(ana, List.of(booking));
        notifier.cancelled(List.of(booking), ana);
        notifier.changed(List.of(booking), ana);
        verify(notifications, never()).enqueue(any());
    }

    @Test
    void siUnGestorCancelaLaReservaElDuenoRecibeElAviso() {
        notifier.cancelled(List.of(booking), admin);
        verify(notifications).enqueue(any());
    }

    @Test
    void conLaPreferenciaActivadaTambienSeAvisaDeLasPropiasAcciones() {
        when(preferences.find(7L)).thenReturn(new NotificationPreferences(true, true, true, true));
        notifier.created(ana, List.of(booking));
        verify(notifications).enqueue(any());
    }
}
