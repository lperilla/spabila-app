package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.LockFilter;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria.SortField;
import com.spabila.domain.user.model.LoginAttemptStatus;
import com.spabila.domain.user.port.in.DeleteLoginAttemptsUseCase;
import com.spabila.domain.user.port.in.SearchLoginAttemptsUseCase;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AdminSecurityController.class)
@SecurityImport
class AdminSecurityControllerTest extends ApiTestSupport {

    @MockitoBean SearchLoginAttemptsUseCase searchLoginAttempts;
    @MockitoBean DeleteLoginAttemptsUseCase deleteLoginAttempts;

    private static final Instant T = Instant.parse("2026-12-15T10:00:00Z");
    private static final String URL = "/api/admin/security/login-attempts";

    @Test
    void elSuperadministradorBuscaConFiltrosOrdenYPagina() throws Exception {
        when(searchLoginAttempts.execute(any())).thenReturn(new PageResult<>(List.of(
                new LoginAttemptStatus("ana@correo.es", 5, T, T.plusSeconds(900), true)), 1, 10, 31));

        mvc.perform(get(URL).with(superAdmin())
                        .param("q", "ana").param("lock", "LOCKED").param("minFailures", "3")
                        .param("from", "2026-12-15T00:00:00Z").param("to", "2026-12-16T00:00:00Z")
                        .param("sort", "FAILURES").param("dir", "asc").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(31))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.items[0].email").value("ana@correo.es"))
                .andExpect(jsonPath("$.items[0].locked").value(true));

        var captor = ArgumentCaptor.forClass(LoginAttemptSearchCriteria.class);
        verify(searchLoginAttempts).execute(captor.capture());
        var c = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals("ana", c.text());
        org.junit.jupiter.api.Assertions.assertEquals(LockFilter.LOCKED, c.lock());
        org.junit.jupiter.api.Assertions.assertEquals(3, c.minFailures());
        org.junit.jupiter.api.Assertions.assertEquals(SortField.FAILURES, c.sortBy());
        org.junit.jupiter.api.Assertions.assertFalse(c.descending());
        org.junit.jupiter.api.Assertions.assertEquals(1, c.page());
        org.junit.jupiter.api.Assertions.assertEquals(10, c.size());
    }

    @Test
    void sinParametrosOrdenaPorUltimoFalloDescendenteYPaginaDeVeinte() throws Exception {
        when(searchLoginAttempts.execute(any())).thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mvc.perform(get(URL).with(superAdmin())).andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(LoginAttemptSearchCriteria.class);
        verify(searchLoginAttempts).execute(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(SortField.LAST_FAILURE, captor.getValue().sortBy());
        org.junit.jupiter.api.Assertions.assertTrue(captor.getValue().descending());
        org.junit.jupiter.api.Assertions.assertEquals(20, captor.getValue().size());
    }

    @Test
    void unaPaginaOUnValorInvalidoEsUnError() throws Exception {
        mvc.perform(get(URL).with(superAdmin()).param("size", "1000"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_SEARCH"));
        mvc.perform(get(URL).with(superAdmin()).param("lock", "QUIZAS")).andExpect(status().isBadRequest());
    }

    @Test
    void borrarUsaLosMismosFiltrosSinPaginarYDevuelveCuantos() throws Exception {
        when(deleteLoginAttempts.execute(any())).thenReturn(4);

        mvc.perform(delete(URL).with(superAdmin()).with(csrf()).param("email", "ana@correo.es").param("lock", "LOCKED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").value(4));

        var captor = ArgumentCaptor.forClass(LoginAttemptSearchCriteria.class);
        verify(deleteLoginAttempts).execute(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals("ana@correo.es", captor.getValue().email());
        org.junit.jupiter.api.Assertions.assertEquals(LockFilter.LOCKED, captor.getValue().lock());
    }

    @Test
    void ningunOtroRolVeNiBorraLaSeguridad() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).with(user())).andExpect(status().isForbidden());
        mvc.perform(get(URL).with(admin())).andExpect(status().isForbidden());
        mvc.perform(delete(URL).with(admin()).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete(URL).with(user()).with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(searchLoginAttempts, deleteLoginAttempts);
    }

    @Test
    void sinTokenCsrfNoSeBorraNada() throws Exception {
        mvc.perform(delete(URL).with(superAdmin())).andExpect(status().isForbidden());
        verifyNoInteractions(deleteLoginAttempts);
    }
}
