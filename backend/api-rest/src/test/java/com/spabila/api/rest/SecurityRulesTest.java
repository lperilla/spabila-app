package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.user.port.in.ChangeUserStatusUseCase;
import com.spabila.domain.user.port.in.ListUsersUseCase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AdminUserController.class)
@SecurityImport
class SecurityRulesTest extends ApiTestSupport {

    @MockitoBean
    ListUsersUseCase listUsers;

    @MockitoBean
    ChangeUserStatusUseCase changeUserStatus;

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
        when(isUserActive.execute(1)).thenReturn(false);

        mvc.perform(get("/api/admin/users").with(admin())).andExpect(status().isUnauthorized());
    }

    @Test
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
}
