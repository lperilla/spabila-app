package com.spabila.domain.user.model;

import static com.spabila.domain.user.model.Role.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void gestorYSuperadministradorGestionanElSitioPeroUsuarioNo() {
        assertTrue(SUPER_ADMIN.isAdmin());
        assertTrue(ADMIN.isAdmin());
        assertFalse(USER.isAdmin());
        assertTrue(SUPER_ADMIN.isSuperAdmin());
        assertFalse(ADMIN.isSuperAdmin());
    }

    @Test
    void quienPuedeGestionarACuien() {
        assertTrue(SUPER_ADMIN.canManage(ADMIN));
        assertTrue(SUPER_ADMIN.canManage(USER));
        assertFalse(SUPER_ADMIN.canManage(SUPER_ADMIN));

        assertTrue(ADMIN.canManage(USER));
        assertFalse(ADMIN.canManage(ADMIN));
        assertFalse(ADMIN.canManage(SUPER_ADMIN));

        assertFalse(USER.canManage(USER));
        assertFalse(USER.canManage(ADMIN));
    }

    @Test
    void cambiarElRolDevuelveOtroUsuarioSinTocarLoDemas() {
        var user = new User(1L, "a@a.es", "Ana", USER, UserStatus.ACTIVE);
        var manager = user.withRole(ADMIN);
        assertEquals(ADMIN, manager.role());
        assertEquals(USER, user.role());
        assertEquals(user.email(), manager.email());
        assertEquals(user.status(), manager.status());
    }
}
