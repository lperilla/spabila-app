package com.spabila.application.user.usecase;

import static com.spabila.application.notification.NotificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import com.spabila.domain.booking.port.out.BookingPort;
import com.spabila.domain.notification.model.Notification;
import com.spabila.domain.notification.model.NotificationType;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.DeleteUserCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class DeleteUserServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final BookingPort bookings = mock(BookingPort.class);
    private final NotificationPort notifications = mock(NotificationPort.class);
    private final DeleteUserService service = new DeleteUserService(users, bookings, directUnitOfWork(),
            accountNotifier(users, notifications, Clock.systemUTC()));

    private final User superAdmin = new User(1L, "su@a.es", "Super", Role.SUPER_ADMIN, UserStatus.ACTIVE);
    private final User manager = new User(5L, "ge@a.es", "Gestor", Role.ADMIN, UserStatus.ACTIVE);
    private final User ana = new User(3L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);

    @Test
    void borraLasReservasLuegoLaCuentaYAvisaAlUsuario() {
        when(users.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(users.findById(3L)).thenReturn(Optional.of(ana));

        service.execute(new DeleteUserCommand(1, 3));

        InOrder order = inOrder(bookings, users);
        order.verify(bookings).deleteByUser(3L);
        order.verify(users).delete(3L);
        List<Notification> sent = enqueued(notifications);
        assertEquals(1, sent.size());
        assertEquals(NotificationType.ACCOUNT_DELETED, sent.get(0).type());
        assertEquals("ana@a.es", sent.get(0).recipientEmail());
    }

    @Test
    void noSePuedeBorrarLaPropiaCuentaNiLaDeOtroSuperadministrador() {
        when(users.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(users.findById(2L)).thenReturn(Optional.of(new User(2L, "su2@a.es", "Super 2", Role.SUPER_ADMIN, UserStatus.ACTIVE)));

        assertEquals("CANNOT_CHANGE_SELF", assertThrows(RuleViolationException.class,
                () -> service.execute(new DeleteUserCommand(1, 1))).code());
        assertEquals("ADMIN_PROTECTED", assertThrows(RuleViolationException.class,
                () -> service.execute(new DeleteUserCommand(1, 2))).code());
        verify(bookings, never()).deleteByUser(anyLong());
        verify(users, never()).delete(anyLong());
        assertTrue(enqueued(notifications).isEmpty());
    }

    @Test
    void elSuperadministradorPuedeBorrarLaCuentaDeUnGestor() {
        when(users.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(users.findById(5L)).thenReturn(Optional.of(manager));

        service.execute(new DeleteUserCommand(1, 5));

        verify(users).delete(5L);
    }

    @Test
    void unGestorNoPuedeBorrarCuentas() {
        when(users.findById(5L)).thenReturn(Optional.of(manager));
        when(users.findById(3L)).thenReturn(Optional.of(ana));

        assertEquals("SUPER_ADMIN_REQUIRED", assertThrows(RuleViolationException.class,
                () -> service.execute(new DeleteUserCommand(5, 3))).code());
        verify(users, never()).delete(anyLong());
    }

    @Test
    void unUsuarioInexistenteEsNotFound() {
        when(users.findById(1L)).thenReturn(Optional.of(superAdmin));
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.execute(new DeleteUserCommand(1, 9)));
    }
}
