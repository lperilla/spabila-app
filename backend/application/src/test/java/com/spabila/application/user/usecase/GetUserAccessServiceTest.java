package com.spabila.application.user.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserAccess;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GetUserAccessServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final GetUserAccessService service = new GetUserAccessService(users);

    @Test
    void unUsuarioInexistenteNoTieneAcceso() {
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertEquals(UserAccess.NONE, service.execute(9L));
    }

    @Test
    void reflejaEstadoContrasenaTemporalYRestablecimiento() {
        Instant at = Instant.parse("2026-12-06T10:00:00Z");
        when(users.findById(3L)).thenReturn(Optional.of(
                new User(3L, "a@a.es", "Ana", Role.USER, UserStatus.ACTIVE, null, null, true, at)));
        when(users.findById(4L)).thenReturn(Optional.of(
                new User(4L, "b@a.es", "Bea", Role.USER, UserStatus.BLOCKED)));

        assertEquals(new UserAccess(true, true, at, Role.USER), service.execute(3L));
        assertFalse(service.execute(4L).active());
    }
}
