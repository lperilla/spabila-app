package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.user.command.DeleteUserCommand;
import com.spabila.domain.user.command.ResetUserPasswordCommand;
import com.spabila.domain.user.model.UserAccess;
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
    void unAdministradorEliminaUnUsuarioYSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(delete("/api/admin/users/3").with(admin())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/3").with(user()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/users/3").with(admin()).with(csrf())).andExpect(status().isNoContent());
        verify(deleteUser).execute(new DeleteUserCommand(1, 3));
    }

    @Test
    void restablecerLaContrasenaDevuelveLaTemporalSinCache() throws Exception {
        when(resetUserPassword.execute(new ResetUserPasswordCommand(1, 3))).thenReturn("Temporal-1234");

        mvc.perform(post("/api/admin/users/3/password-reset").with(user()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/users/3/password-reset").with(admin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.temporaryPassword").value("Temporal-1234"));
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
}
