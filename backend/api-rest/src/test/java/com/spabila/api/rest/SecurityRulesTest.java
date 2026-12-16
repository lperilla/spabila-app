package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.user.command.ChangeUserRoleCommand;
import com.spabila.domain.user.command.DeleteUserCommand;
import com.spabila.domain.user.command.ResetUserPasswordCommand;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserAccess;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.ChangeUserRoleUseCase;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.DeleteUserUseCase;
import com.spabila.domain.user.port.in.ResetUserPasswordUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import java.util.List;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AdminUserController.class)
@SecurityImport
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SecurityRulesTest extends ApiTestSupport {

    @MockitoBean
    ListUsersUseCase listUsers;

    @MockitoBean
    ChangeUserStatusUseCase changeUserStatus;

    @MockitoBean
    DeleteUserUseCase deleteUser;

    @MockitoBean
    ResetUserPasswordUseCase resetUserPassword;

    @MockitoBean
    ChangeUserRoleUseCase changeUserRole;

    @Test
    void sinSesionLaApiResponde401() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void unUsuarioNormalNoEntraEnAdministracion() throws Exception {
        mvc.perform(get("/api/admin/users").with(user())).andExpect(status().isForbidden());
    }

    @Test
    void unAdministradorSiEntra() throws Exception {
        when(listUsers.execute(any())).thenReturn(List.of());

        mvc.perform(get("/api/admin/users").with(admin())).andExpect(status().isOk());
    }

    @Test
    void unaEscrituraSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/api/admin/users/3/status").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unUsuarioBloqueadoPierdeLaSesionEnLaSiguientePeticion() throws Exception {
        when(getUserAccess.execute(1)).thenReturn(UserAccess.NONE);

        mvc.perform(get("/api/admin/users").with(admin())).andExpect(status().isUnauthorized());
    }

    // Va la primera: csrf() de spring-security-test cambia el repositorio de tokens de la cadena compartida
    // y las pruebas posteriores dejarían de ver la cookie real.
    @Test
    @Order(1)
    void laRespuestaTraeLaCookieDeCsrfLegiblePorJs() throws Exception {
        mvc.perform(get("/api/admin/users").with(admin()))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    void conTokenCsrfLaEscrituraLlegaAlControlador() throws Exception {
        mvc.perform(post("/api/admin/users/3/status").with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INVALID\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soloElSuperadministradorEliminaUnUsuarioYSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(delete("/api/admin/users/3").with(superAdmin())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/3").with(user()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/3").with(admin()).with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(deleteUser);
        mvc.perform(delete("/api/admin/users/3").with(superAdmin()).with(csrf())).andExpect(status().isNoContent());
        verify(deleteUser).execute(new DeleteUserCommand(2, 3));
    }

    @Test
    void restablecerLaContrasenaDevuelveLaTemporalSinCache() throws Exception {
        when(resetUserPassword.execute(new ResetUserPasswordCommand(2, 3))).thenReturn("Temporal-1234");

        mvc.perform(post("/api/admin/users/3/password-reset").with(user()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/3/password-reset").with(admin()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/3/password-reset").with(superAdmin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.temporaryPassword").value("Temporal-1234"));
    }

    @Test
    void soloElSuperadministradorCambiaElRolYSoloAGestorOUsuario() throws Exception {
        var json = "{\"role\":\"ADMIN\"}";
        when(changeUserRole.execute(new ChangeUserRoleCommand(2, 3, Role.ADMIN)))
                .thenReturn(new User(3L, "ana@a.es", "Ana", Role.ADMIN, UserStatus.ACTIVE));

        mvc.perform(post("/api/admin/users/3/role").with(admin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/3/role").with(user()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        verifyNoInteractions(changeUserRole);
        mvc.perform(post("/api/admin/users/3/role").with(superAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(post("/api/admin/users/3/role").with(superAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"NADA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elSuperadministradorTambienVeLaListaYApruebaUsuarios() throws Exception {
        when(changeUserStatus.execute(any()))
                .thenReturn(new User(3L, "ana@a.es", "Ana", Role.USER, UserStatus.ACTIVE));

        mvc.perform(get("/api/admin/users").with(superAdmin())).andExpect(status().isOk());
        mvc.perform(post("/api/admin/users/3/status").with(superAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void unRolDegradadoSurteEfectoSinVolverAEntrar() throws Exception {
        // La sesión se abrió como gestor, pero la cuenta ya es de usuario: en esta petición vale el rol actual.
        when(getUserAccess.execute(1)).thenReturn(new UserAccess(true, false, null, Role.USER));

        mvc.perform(get("/api/admin/users").with(admin())).andExpect(status().isForbidden());
    }

    @Test
    void conUnaContrasenaTemporalSoloSePuedeCambiarla() throws Exception {
        when(getUserAccess.execute(7)).thenReturn(new UserAccess(true, true, null));

        mvc.perform(get("/api/admin/users").with(loggedAs(7, "ADMIN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    void unaSesionAnteriorAlRestablecimientoSeCierra() throws Exception {
        when(getUserAccess.execute(1)).thenReturn(new UserAccess(true, true, java.time.Instant.now()));

        // Sin LOGIN_AT en la sesión: se trata como anterior al restablecimiento.
        mvc.perform(get("/api/admin/users").with(admin())).andExpect(status().isUnauthorized());
    }

    @Test
    void unaSesionMasVieja_queSuVidaMaximaSeCierra() throws Exception {
        when(getUserAccess.execute(1)).thenReturn(new UserAccess(true, false, null));
        var session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute(com.spabila.api.rest.security.SessionKeys.LOGIN_AT,
                java.time.Instant.now().minus(java.time.Duration.ofHours(13)));

        mvc.perform(get("/api/admin/users").with(admin()).session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void unaSesionDentroDeSuVidaMaximaSigueValiendo() throws Exception {
        when(getUserAccess.execute(1)).thenReturn(new UserAccess(true, false, null));
        var session = new org.springframework.mock.web.MockHttpSession();
        session.setAttribute(com.spabila.api.rest.security.SessionKeys.LOGIN_AT,
                java.time.Instant.now().minus(java.time.Duration.ofHours(11)));

        mvc.perform(get("/api/admin/users").with(admin()).session(session)).andExpect(status().isOk());
    }
}
