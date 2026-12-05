package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangePasswordCommand;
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

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final ChangePasswordService service = new ChangePasswordService(users, hasher);

    @BeforeEach
    void setUp() {
        var user = new User(1L, "ana@correo.es", "Ana", Role.USER, UserStatus.ACTIVE);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(users.findCredentialsByEmail("ana@correo.es")).thenReturn(Optional.of(new UserCredentials(user, "HASH")));
        when(hasher.matches("actual-123", "HASH")).thenReturn(true);
        when(hasher.hash("nueva-1234")).thenReturn("NUEVO");
    }

    @Test
    void changesTheHashWhenTheCurrentPasswordMatches() {
        service.execute(new ChangePasswordCommand(1L, "actual-123", "nueva-1234"));
        verify(users).updatePasswordHash(1L, "NUEVO");
    }

    @Test
    void rejectsWrongCurrentPassword() {
        var e = assertThrows(RuleViolationException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "otra-cosa", "nueva-1234")));
        assertEquals("WRONG_PASSWORD", e.code());
        verify(users, never()).updatePasswordHash(anyLong(), anyString());
    }

    @Test
    void rejectsSamePassword() {
        var e = assertThrows(RuleViolationException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "actual-123", "actual-123")));
        assertEquals("SAME_PASSWORD", e.code());
    }

    @Test
    void rejectsShortOrLongNewPassword() {
        assertThrows(IllegalArgumentException.class, () -> service.execute(new ChangePasswordCommand(1L, "actual-123", "corta")));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new ChangePasswordCommand(1L, "actual-123", "x".repeat(73))));
        verify(users, never()).updatePasswordHash(anyLong(), anyString());
    }
}
