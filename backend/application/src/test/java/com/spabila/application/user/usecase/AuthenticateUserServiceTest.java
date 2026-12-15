package com.spabila.application.user.usecase;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.TooManyAttemptsException;
import com.spabila.domain.user.model.LoginAttempt;
import com.spabila.domain.user.port.out.LoginAttemptPort;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthenticateUserServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final LoginAttemptPort attempts = mock(LoginAttemptPort.class);
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private AuthenticateUserService service;

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("FILLER");
        service = new AuthenticateUserService(users, hasher, attempts, Clock.fixed(NOW, ZoneOffset.UTC));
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

    @Test
    void aFailureIsRecordedAndPurgesOldRecords() {
        givenUser(UserStatus.ACTIVE);
        assertEquals("BAD_CREDENTIALS", codeOf("ana@correo.es", "mala"));
        verify(attempts).save(LoginAttempt.firstFailure("ana@correo.es", NOW));
        verify(attempts).deleteLastFailureBefore(NOW.minus(LoginAttempt.RETENTION));
    }

    @Test
    void unknownEmailsAreAlsoCountedSoTheLockDoesNotRevealAccounts() {
        when(users.findCredentialsByEmail("x@x.es")).thenReturn(Optional.empty());
        assertEquals("BAD_CREDENTIALS", codeOf("x@x.es", "lo-que-sea"));
        verify(attempts).save(LoginAttempt.firstFailure("x@x.es", NOW));
    }

    @Test
    void theFailureThatExhaustsAttemptsAnnouncesTheLock() {
        givenUser(UserStatus.ACTIVE);
        LoginAttempt four = LoginAttempt.firstFailure("ana@correo.es", NOW.minusSeconds(30));
        for (int i = 1; i < LoginAttempt.MAX_FAILURES - 1; i++) {
            four = four.failedAt(NOW.minusSeconds(30 - i));
        }
        when(attempts.find("ana@correo.es")).thenReturn(Optional.of(four));

        var e = assertThrows(TooManyAttemptsException.class,
                () -> service.execute(new AuthenticateUserCommand("ana@correo.es", "mala")));

        assertEquals("TOO_MANY_ATTEMPTS", e.code());
        assertEquals(LoginAttempt.LOCK_DURATION, e.retryAfter());
        verify(attempts).save(argThat(a -> a.failures() == LoginAttempt.MAX_FAILURES && a.lockedUntil() != null));
    }

    @Test
    void lockedEmailIsRejectedEvenWithTheRightPasswordAndWithoutHashing() {
        givenUser(UserStatus.ACTIVE);
        when(hasher.matches("secreto123", "HASH")).thenReturn(true);
        var locked = new LoginAttempt("ana@correo.es", LoginAttempt.MAX_FAILURES, NOW.minusSeconds(60),
                NOW.plus(Duration.ofMinutes(10)));
        when(attempts.find("ana@correo.es")).thenReturn(Optional.of(locked));

        var e = assertThrows(TooManyAttemptsException.class,
                () -> service.execute(new AuthenticateUserCommand("ana@correo.es", "secreto123")));

        assertEquals(Duration.ofMinutes(10), e.retryAfter());
        verify(hasher, never()).matches(anyString(), anyString());
        verify(attempts, never()).save(any());
    }

    @Test
    void afterTheLockEndsAFailureStartsCountingAgain() {
        givenUser(UserStatus.ACTIVE);
        var expired = new LoginAttempt("ana@correo.es", LoginAttempt.MAX_FAILURES, NOW.minus(Duration.ofMinutes(20)),
                NOW.minus(Duration.ofMinutes(5)));
        when(attempts.find("ana@correo.es")).thenReturn(Optional.of(expired));

        assertEquals("BAD_CREDENTIALS", codeOf("ana@correo.es", "mala"));

        verify(attempts).save(argThat(a -> a.failures() == 1 && a.lockedUntil() == null));
    }

    @Test
    void aSuccessfulLoginForgetsPreviousFailures() {
        givenUser(UserStatus.ACTIVE);
        when(hasher.matches("secreto123", "HASH")).thenReturn(true);
        when(attempts.find("ana@correo.es")).thenReturn(Optional.of(LoginAttempt.firstFailure("ana@correo.es", NOW)));

        service.execute(new AuthenticateUserCommand("ana@correo.es", "secreto123"));

        verify(attempts).clear("ana@correo.es");
    }

    @Test
    void aSuccessfulLoginWithoutPreviousFailuresDoesNotTouchTheStore() {
        givenUser(UserStatus.ACTIVE);
        when(hasher.matches("secreto123", "HASH")).thenReturn(true);

        service.execute(new AuthenticateUserCommand("ana@correo.es", "secreto123"));

        verify(attempts, never()).clear(anyString());
        verify(attempts, never()).save(any());
    }

    @Test
    void emailsThatCannotExistAreNotRegistered() {
        String huge = "a".repeat(LoginAttempt.MAX_EMAIL_LENGTH) + "@x.es";
        when(users.findCredentialsByEmail(huge)).thenReturn(Optional.empty());

        assertEquals("BAD_CREDENTIALS", codeOf(huge, "mala"));

        verifyNoInteractions(attempts);
    }
}
