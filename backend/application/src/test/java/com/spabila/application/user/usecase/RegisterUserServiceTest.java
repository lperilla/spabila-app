package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import static com.spabila.application.notification.NotificationFixtures.*;

import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.CaptchaPort;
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
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final CaptchaPort captcha = mock(CaptchaPort.class);
    private final RegisterUserService service = new RegisterUserService(users, hasher, captcha, directUnitOfWork(),
            accountNotifier(users, notifications, java.time.Clock.systemUTC()));

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("HASH");
        when(users.create(any(), anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createsPendingUserWithNormalizedEmailAndHashedPassword() {
        service.execute(new RegisterUserCommand("  Ana@Correo.ES ", " Ana López ", "Secreto-123!x", null));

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
                () -> service.execute(new RegisterUserCommand("ana@correo.es", "Ana", "Secreto-123!x", null)));
        assertEquals("EMAIL_TAKEN", ex.code());
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("sin-arroba", "Ana", "Secreto-123!x", null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(new RegisterUserCommand("a@b.es", " ", "Secreto-123!x", null)));
        verify(users, never()).create(any(), anyString());
    }

    @Test
    void rejectsPasswordsThatBreakThePolicy() {
        assertEquals("PASSWORD_TOO_SHORT", codeOf("a@b.es", "Corta-1!"));
        assertEquals("PASSWORD_TOO_LONG", codeOf("a@b.es", "Aa1!" + "x".repeat(69)));
        assertEquals("PASSWORD_WEAK", codeOf("a@b.es", "sin-mayusculas-1!"));
        assertEquals("PASSWORD_TOO_COMMON", codeOf("a@b.es", "Password1!"));
        assertEquals("PASSWORD_CONTAINS_PERSONAL_DATA", codeOf("ana.lopez@b.es", "Ana.Lopez-2024!"));
        verify(users, never()).create(any(), anyString());
    }

    private String codeOf(String email, String password) {
        return assertThrows(RuleViolationException.class,
                () -> service.execute(new RegisterUserCommand(email, "Ana", password, null))).code();
    }

    @Test
    void withCaptchaDisabledNoTokenIsNeeded() {
        when(captcha.enabled()).thenReturn(false);
        service.execute(new RegisterUserCommand("ana@correo.es", "Ana", "Secreto-123!x", null));
        verify(captcha, never()).verify(any());
        verify(users).create(any(), eq("HASH"));
    }

    @Test
    void withCaptchaEnabledAValidTokenIsRequired() {
        when(captcha.enabled()).thenReturn(true);
        when(captcha.verify("token-bueno")).thenReturn(true);
        service.execute(new RegisterUserCommand("ana@correo.es", "Ana", "Secreto-123!x", "token-bueno"));
        verify(users).create(any(), eq("HASH"));
    }

    @Test
    void aFailedCaptchaStopsBeforeTouchingTheDatabaseOrHashing() {
        when(captcha.enabled()).thenReturn(true);
        when(captcha.verify("token-malo")).thenReturn(false);
        var ex = assertThrows(RuleViolationException.class,
                () -> service.execute(new RegisterUserCommand("ana@correo.es", "Ana", "Secreto-123!x", "token-malo")));
        assertEquals("CAPTCHA_FAILED", ex.code());
        verifyNoInteractions(users);
        verify(hasher, never()).hash(anyString());
    }
}
