package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.user.model.UserAccess;
import com.spabila.domain.user.port.in.GetUserAccessUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Base de las pruebas de controladores: casos de uso simulados y la seguridad real. */
abstract class ApiTestSupport {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    GetUserAccessUseCase getUserAccess;

    @BeforeEach
    void usersAreActive() {
        when(getUserAccess.execute(anyLong())).thenReturn(new UserAccess(true, false, null));
    }

    static RequestPostProcessor loggedAs(long id, String role) {
        var principal = new AppPrincipal(id, "u" + id + "@example.com", "Usuario " + id, role);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.authorities()));
    }

    static RequestPostProcessor user() {
        return loggedAs(7, "USER");
    }

    static RequestPostProcessor admin() {
        return loggedAs(1, "ADMIN");
    }

    static RequestPostProcessor superAdmin() {
        return loggedAs(2, "SUPER_ADMIN");
    }
}
