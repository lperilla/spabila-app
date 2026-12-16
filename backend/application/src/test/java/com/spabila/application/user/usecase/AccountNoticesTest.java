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
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.user.command.ChangeUserStatusCommand;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserCredentials;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.PasswordHasherPort;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Avisos de cuenta: alta, estado y contraseña. */
class AccountNoticesTest {

    private final UserPort users = mock(UserPort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final Clock clock = Clock.systemUTC();

    private final User admin1 = new User(1L, "ad1@a.es", "Admin Uno", Role.ADMIN, UserStatus.ACTIVE);
    private final User admin2 = new User(2L, "ad2@a.es", "Admin Dos", Role.ADMIN, UserStatus.ACTIVE);
    private final User normal = new User(3L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);
    private final User pending = new User(4L, "pep@a.es", "Pep", Role.USER, UserStatus.PENDING);

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("HASH");
        when(users.create(any(), anyString())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            return new User(9L, u.email(), u.fullName(), u.role(), u.status());
        });
        when(users.findAll(UserStatus.ACTIVE)).thenReturn(List.of(admin1, normal, admin2));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(users.findById(4L)).thenReturn(Optional.of(pending));
        when(users.findById(3L)).thenReturn(Optional.of(normal));
        when(users.findById(1L)).thenReturn(Optional.of(admin1));
    }

    private ChangeUserStatusService changeStatus() {
        return new ChangeUserStatusService(users, directUnitOfWork(), accountNotifier(users, notifications, clock));
    }

    @Test
    void registeringTellsThePersonAndEveryActiveAdminButNoOneElse() {
        new RegisterUserService(users, hasher, noCaptcha(), directUnitOfWork(), accountNotifier(users, notifications, clock))
                .execute(new RegisterUserCommand("nueva@a.es", "Nueva", "Secreto-123!x", null));

        List<Notification> sent = enqueued(notifications);
        assertEquals(3, sent.size());
        assertEquals(NotificationType.ACCOUNT_REQUESTED, sent.get(0).type());
        assertEquals("nueva@a.es", sent.get(0).recipientEmail());
        assertEquals(List.of("ad1@a.es", "ad2@a.es"), sent.subList(1, 3).stream().map(Notification::recipientEmail).toList());
        assertTrue(sent.subList(1, 3).stream().allMatch(n -> n.type() == NotificationType.ADMIN_NEW_REQUEST));
        assertEquals("nueva@a.es", sent.get(1).data().get("requesterEmail"));
    }

    @Test
    void aFailedRegistrationSendsNothing() {
        when(users.existsByEmail("nueva@a.es")).thenReturn(true);
        assertThrows(RuleViolationException.class,
                () -> new RegisterUserService(users, hasher, noCaptcha(), directUnitOfWork(), accountNotifier(users, notifications, clock))
                        .execute(new RegisterUserCommand("nueva@a.es", "Nueva", "Secreto-123!x", null)));
        verifyNoInteractions(notifications);
    }

    @Test
    void approvingTellsThePerson() {
        changeStatus().execute(new ChangeUserStatusCommand(1L, 4L, UserStatus.ACTIVE));

        var notice = enqueued(notifications).get(0);
        assertEquals(NotificationType.ACCOUNT_APPROVED, notice.type());
        assertEquals("pep@a.es", notice.recipientEmail());
    }

    @Test
    void blockingAndReactivatingAreDifferentNotices() {
        changeStatus().execute(new ChangeUserStatusCommand(1L, 3L, UserStatus.BLOCKED));
        when(users.findById(3L)).thenReturn(Optional.of(normal.withStatus(UserStatus.BLOCKED)));
        changeStatus().execute(new ChangeUserStatusCommand(1L, 3L, UserStatus.ACTIVE));

        assertEquals(List.of(NotificationType.ACCOUNT_BLOCKED, NotificationType.ACCOUNT_REACTIVATED),
                enqueued(notifications).stream().map(Notification::type).toList());
    }

    @Test
    void rejectingTellsThePerson() {
        changeStatus().execute(new ChangeUserStatusCommand(1L, 4L, UserStatus.REJECTED));
        assertEquals(NotificationType.ACCOUNT_REJECTED, enqueued(notifications).get(0).type());
    }

    @Test
    void aForbiddenStatusChangeSendsNothing() {
        assertThrows(RuleViolationException.class,
                () -> changeStatus().execute(new ChangeUserStatusCommand(1L, 1L, UserStatus.BLOCKED)));
        assertThrows(RuleViolationException.class,
                () -> changeStatus().execute(new ChangeUserStatusCommand(1L, 4L, UserStatus.BLOCKED)));
        verifyNoInteractions(notifications);
    }

    @Test
    void changingThePasswordSendsANoticeWithoutAnyPassword() {
        when(users.findCredentialsByEmail("ana@a.es")).thenReturn(Optional.of(new UserCredentials(normal, "HASH-VIEJO")));
        when(hasher.matches("actual-123", "HASH-VIEJO")).thenReturn(true);

        new ChangePasswordService(users, hasher, clock, directUnitOfWork(), accountNotifier(users, notifications, clock))
                .execute(new ChangePasswordCommand(3L, "actual-123", "Nueva-1234!x"));

        var notice = enqueued(notifications).get(0);
        assertEquals(NotificationType.PASSWORD_CHANGED, notice.type());
        assertEquals("ana@a.es", notice.recipientEmail());
        assertTrue(notice.data().isEmpty(), "el aviso no lleva datos y menos aún contraseñas");
    }

    @Test
    void aWrongPasswordSendsNothing() {
        when(users.findCredentialsByEmail("ana@a.es")).thenReturn(Optional.of(new UserCredentials(normal, "HASH-VIEJO")));
        when(hasher.matches(anyString(), anyString())).thenReturn(false);

        assertThrows(RuleViolationException.class,
                () -> new ChangePasswordService(users, hasher, clock, directUnitOfWork(), accountNotifier(users, notifications, clock))
                        .execute(new ChangePasswordCommand(3L, "mala", "Nueva-1234!x")));

        verifyNoInteractions(notifications);
        verify(users, never()).updatePasswordHash(anyLong(), anyString(), any());
    }

    private static com.spabila.domain.user.port.out.CaptchaPort noCaptcha() {
        var captcha = mock(com.spabila.domain.user.port.out.CaptchaPort.class);
        when(captcha.enabled()).thenReturn(false);
        return captcha;
    }
}
