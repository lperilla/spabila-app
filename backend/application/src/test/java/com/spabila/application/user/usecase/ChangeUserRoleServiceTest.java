package com.spabila.application.user.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.user.command.ChangeUserRoleCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.out.UserPort;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ChangeUserRoleServiceTest {

    private final UserPort users = mock(UserPort.class);
    private final ChangeUserRoleService service = new ChangeUserRoleService(users);

    private final User superAdmin = new User(1L, "su@a.es", "Super", Role.SUPER_ADMIN, UserStatus.ACTIVE);
    private final User manager = new User(5L, "ge@a.es", "Gestor", Role.ADMIN, UserStatus.ACTIVE);
    private final User ana = new User(3L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE);

    private String codeOf(ChangeUserRoleCommand command) {
        return assertThrows(RuleViolationException.class, () -> service.execute(command)).code();
    }

    private void given(User... all) {
        for (User u : all) {
            when(users.findById(u.id())).thenReturn(Optional.of(u));
        }
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void elSuperadministradorHaceGestorAUnUsuarioYLoDevuelve() {
        given(superAdmin, ana, manager);

        assertEquals(Role.ADMIN, service.execute(new ChangeUserRoleCommand(1, 3, Role.ADMIN)).role());
        assertEquals(Role.USER, service.execute(new ChangeUserRoleCommand(1, 5, Role.USER)).role());
        verify(users).save(ana.withRole(Role.ADMIN));
        verify(users).save(manager.withRole(Role.USER));
    }

    @Test
    void sinCambioRealNoSeGuardaNada() {
        given(superAdmin, ana);

        assertEquals(Role.USER, service.execute(new ChangeUserRoleCommand(1, 3, Role.USER)).role());
        verify(users, never()).save(any());
    }

    @Test
    void unGestorNoPuedeCambiarRoles() {
        given(manager, ana);
        assertEquals("SUPER_ADMIN_REQUIRED", codeOf(new ChangeUserRoleCommand(5, 3, Role.ADMIN)));
        verify(users, never()).save(any());
    }

    @Test
    void nuncaSeAsignaElRolDeSuperadministradorNiSeCambiaElPropioNiElDeOtroSuperadministrador() {
        given(superAdmin, ana, new User(2L, "su2@a.es", "Super 2", Role.SUPER_ADMIN, UserStatus.ACTIVE));

        assertEquals("INVALID_ROLE", codeOf(new ChangeUserRoleCommand(1, 3, Role.SUPER_ADMIN)));
        assertEquals("INVALID_ROLE", codeOf(new ChangeUserRoleCommand(1, 3, null)));
        assertEquals("CANNOT_CHANGE_SELF", codeOf(new ChangeUserRoleCommand(1, 1, Role.USER)));
        assertEquals("ADMIN_PROTECTED", codeOf(new ChangeUserRoleCommand(1, 2, Role.USER)));
        verify(users, never()).save(any());
    }

    @Test
    void soloSeCambiaElRolDeCuentasActivas() {
        given(superAdmin, new User(4L, "p@a.es", "Pepe", Role.USER, UserStatus.PENDING));
        assertEquals("USER_NOT_ACTIVE", codeOf(new ChangeUserRoleCommand(1, 4, Role.ADMIN)));
    }
}
