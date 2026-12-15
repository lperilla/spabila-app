package com.spabila.application.user.usecase;

import static com.spabila.application.notification.NotificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ResetUserPasswordCommand;
import com.spabila.domain.user.model.PasswordPolicy;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ResetUserPasswordServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:00:00Z");

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final ResetUserPasswordService service = new ResetUserPasswordService(users, hasher, directUnitOfWork(),
            accountNotifier(users, notifications, clock), clock, new Random(7));

    private final User ana = new User(3L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);

    @Test
    void guardaElHashDeUnaTemporalValidaYAvisaSinLaContrasena() {
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "su@a.es", "Super", Role.SUPER_ADMIN, UserStatus.ACTIVE)));
        when(users.findById(3L)).thenReturn(Optional.of(ana));
        when(hasher.hash(anyString())).thenReturn("HASH");

        String temporary = service.execute(new ResetUserPasswordCommand(1, 3));

        assertDoesNotThrow(() -> PasswordPolicy.validate(temporary, "ana@a.es", "Ana"));
        verify(hasher).hash(temporary);
        verify(users).resetPassword(3L, "HASH", NOW);
        List<Notification> sent = enqueued(notifications);
        assertEquals(1, sent.size());
        assertEquals(NotificationType.PASSWORD_RESET_BY_ADMIN, sent.get(0).type());
        assertTrue(sent.get(0).data().values().stream().noneMatch(v -> v.contains(temporary)));
    }

    @Test
    void noSePuedeRestablecerLaPropiaCuentaNiLaDeOtroSuperadministrador() {
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "su@a.es", "Super", Role.SUPER_ADMIN, UserStatus.ACTIVE)));
        when(users.findById(2L)).thenReturn(Optional.of(new User(2L, "su2@a.es", "Super 2", Role.SUPER_ADMIN, UserStatus.ACTIVE)));

        assertEquals("CANNOT_CHANGE_SELF", assertThrows(RuleViolationException.class,
                () -> service.execute(new ResetUserPasswordCommand(1, 1))).code());
        assertEquals("ADMIN_PROTECTED", assertThrows(RuleViolationException.class,
                () -> service.execute(new ResetUserPasswordCommand(1, 2))).code());
        verify(users, never()).resetPassword(anyLong(), any(), any());
        assertTrue(enqueued(notifications).isEmpty());
    }

    @Test
    void unGestorNoPuedeRestablecerContrasenas() {
        when(users.findById(5L)).thenReturn(Optional.of(new User(5L, "ge@a.es", "Gestor", Role.ADMIN, UserStatus.ACTIVE)));
        when(users.findById(3L)).thenReturn(Optional.of(ana));

        assertEquals("SUPER_ADMIN_REQUIRED", assertThrows(RuleViolationException.class,
                () -> service.execute(new ResetUserPasswordCommand(5, 3))).code());
        verify(users, never()).resetPassword(anyLong(), any(), any());
    }
}
