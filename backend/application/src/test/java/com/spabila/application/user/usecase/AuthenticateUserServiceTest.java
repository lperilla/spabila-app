package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthenticateUserServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private AuthenticateUserService service;

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("FILLER");
        service = new AuthenticateUserService(users, hasher);
    }

    private void givenUser(UserStatus status) {
        var user = new User(1L, "ana@correo.es", "Ana", Role.USER, status);
        when(users.findCredentialsByEmail("ana@correo.es")).thenReturn(Optional.of(new UserCredentials(user, "HASH")));
    }

    private String codeOf(String email, String password) {
        return assertThrows(RuleViolationException.class,
                () -> service.execute(new AuthenticateUserCommand(email, password))).code();
    }

    @Test
    void returnsUserWhenActiveAndPasswordMatches() {
        givenUser(UserStatus.ACTIVE);
        when(hasher.matches("secreto123", "HASH")).thenReturn(true);
        assertEquals(1L, service.execute(new AuthenticateUserCommand(" Ana@Correo.es ", "secreto123")).id());
    }

    @Test
    void wrongPasswordIsBadCredentials() {
        givenUser(UserStatus.ACTIVE);
        assertEquals("BAD_CREDENTIALS", codeOf("ana@correo.es", "mala"));
    }

    @Test
    void unknownEmailIsBadCredentialsAndStillHashes() {
        when(users.findCredentialsByEmail("x@x.es")).thenReturn(Optional.empty());
        assertEquals("BAD_CREDENTIALS", codeOf("x@x.es", "lo-que-sea"));
        verify(hasher).matches("lo-que-sea", "FILLER");
    }

    @Test
    void nonActiveStatesAreReportedOnlyAfterPasswordCheck() {
        when(hasher.matches("secreto123", "HASH")).thenReturn(true);
        givenUser(UserStatus.PENDING);
        assertEquals("ACCOUNT_PENDING", codeOf("ana@correo.es", "secreto123"));
        givenUser(UserStatus.REJECTED);
        assertEquals("ACCOUNT_REJECTED", codeOf("ana@correo.es", "secreto123"));
        givenUser(UserStatus.BLOCKED);
        assertEquals("ACCOUNT_BLOCKED", codeOf("ana@correo.es", "secreto123"));
    }

    @Test
    void pendingAccountWithWrongPasswordDoesNotRevealStatus() {
        givenUser(UserStatus.PENDING);
        assertEquals("BAD_CREDENTIALS", codeOf("ana@correo.es", "mala"));
    }
}
