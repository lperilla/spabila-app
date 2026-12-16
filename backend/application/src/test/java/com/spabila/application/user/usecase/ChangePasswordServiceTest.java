package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ChangePasswordServiceTest {

    private static final java.time.Clock CLOCK =
            java.time.Clock.fixed(java.time.Instant.parse("2026-12-16T10:00:00Z"), java.time.ZoneOffset.UTC);
    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final ChangePasswordService service = new ChangePasswordService(users, hasher, CLOCK, directUnitOfWork(),
            accountNotifier(users, notifications, java.time.Clock.systemUTC()));

    @BeforeEach
    void setUp() {
        var user = new User(1L, "ana.lopez@correo.es", "Ana López", Role.USER, UserStatus.ACTIVE);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(users.findCredentialsByEmail("ana.lopez@correo.es")).thenReturn(Optional.of(new UserCredentials(user, "HASH")));
        when(hasher.matches("Actual-1234!", "HASH")).thenReturn(true);
        when(hasher.hash("Nueva-1234!x")).thenReturn("NUEVO");
    }

    @Test
    void changesTheHashWhenTheCurrentPasswordMatches() {
        service.execute(new ChangePasswordCommand(1L, "Actual-1234!", "Nueva-1234!x"));
        verify(users).updatePasswordHash(1L, "NUEVO", CLOCK.instant());
    }

    @Test
    void rejectsWrongCurrentPassword() {
        var e = assertThrows(RuleViolationException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "Otra-cosa-1!", "Nueva-1234!x")));
        assertEquals("WRONG_PASSWORD", e.code());
        verify(users, never()).updatePasswordHash(anyLong(), anyString(), any());
    }

    @Test
    void rejectsSamePassword() {
        var e = assertThrows(RuleViolationException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "Actual-1234!", "Actual-1234!")));
        assertEquals("SAME_PASSWORD", e.code());
    }

    @Test
    void rejectsPasswordsThatBreakThePolicy() {
        assertEquals("PASSWORD_TOO_SHORT", codeOf("Corta-1!"));
        assertEquals("PASSWORD_TOO_LONG", codeOf("Aa1!" + "x".repeat(69)));
        assertEquals("PASSWORD_WEAK", codeOf("sin-mayusculas-1!"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("Password1!"));
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("Ana.Lopez-2024!"));
        verify(users, never()).updatePasswordHash(anyLong(), anyString(), any());
    }

    private String codeOf(String next) {
        return assertThrows(RuleViolationException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "Actual-1234!", next))).code();
    }
}
