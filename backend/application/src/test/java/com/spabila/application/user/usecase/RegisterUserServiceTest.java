package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RegisterUserServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final RegisterUserService service = new RegisterUserService(users, hasher);

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("HASH");
        when(users.create(any(), anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createsPendingUserWithNormalizedEmailAndHashedPassword() {
        service.execute(new RegisterUserCommand("  Ana@Correo.ES ", " Ana López ", "secreto123"));

        var user = ArgumentCaptor.forClass(User.class);
        verify(users).create(user.capture(), eq("HASH"));
        assertEquals("ana@correo.es", user.getValue().email());
        assertEquals("Ana López", user.getValue().fullName());
        assertEquals(Role.USER, user.getValue().role());
        assertEquals(UserStatus.PENDING, user.getValue().status());
    }

    @Test
    void rejectsDuplicatedEmail() {
        when(users.existsByEmail("ana@correo.es")).thenReturn(true);
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new RegisterUserCommand("ana@correo.es", "Ana", "secreto123")));
        assertEquals("EMAIL_TAKEN", ex.code());
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("sin-arroba", "Ana", "secreto123")));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("a@b.es", " ", "secreto123")));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("a@b.es", "Ana", "corta")));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("a@b.es", "Ana", "x".repeat(73))));
        verify(users, never()).create(any(), anyString());
    }
}
