package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.site.command.SetSiteLogoCommand;
import com.spabila.domain.site.command.UpdateSiteNameCommand;
import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.in.GetSiteInfoUseCase;
import com.spabila.domain.site.port.in.GetSiteLogoUseCase;
import com.spabila.domain.site.port.in.RemoveSiteLogoUseCase;
import com.spabila.domain.site.port.in.SetSiteLogoUseCase;
import com.spabila.domain.site.port.in.UpdateSiteNameUseCase;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(SiteController.class)
@SecurityImport
class SiteControllerTest extends ApiTestSupport {

    @MockitoBean GetSiteInfoUseCase getSiteInfo;
    @MockitoBean GetSiteLogoUseCase getSiteLogo;
    @MockitoBean UpdateSiteNameUseCase updateSiteName;
    @MockitoBean SetSiteLogoUseCase setSiteLogo;
    @MockitoBean RemoveSiteLogoUseCase removeSiteLogo;

    private static final Instant T = Instant.parse("2026-12-05T10:00:00Z");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};

    @Test
    void laInformacionDelSitioEsPublica() throws Exception {
        when(getSiteInfo.execute()).thenReturn(new SiteInfo("Acme", T));

        mvc.perform(get("/api/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme"))
                .andExpect(jsonPath("$.hasLogo").value(true))
                .andExpect(jsonPath("$.logoVersion").value(T.toEpochMilli()));
    }

    @Test
    void sinNombreNiLogoNoHayVersion() throws Exception {
        when(getSiteInfo.execute()).thenReturn(new SiteInfo(null, null));

        mvc.perform(get("/api/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasLogo").value(false))
                .andExpect(jsonPath("$.logoVersion").doesNotExist());
    }

    @Test
    void elLogoSeSirveSinSesionConSuTipoYSuEtag() throws Exception {
        when(getSiteLogo.execute()).thenReturn(new SiteLogo("image/png", PNG, T));

        mvc.perform(get("/api/site/logo"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("ETag", "\"" + T.toEpochMilli() + "\""))
                .andExpect(content().bytes(PNG));
    }

    @Test
    void sinLogoEs404() throws Exception {
        when(getSiteLogo.execute()).thenThrow(new NotFoundException("SiteLogo", 1));

        mvc.perform(get("/api/site/logo")).andExpect(status().isNotFound());
    }

    @Test
    void soloLosAdministradoresModificanElSitio() throws Exception {
        var file = new MockMultipartFile("file", "logo", "image/png", PNG);
        var json = "{\"name\":\"Acme\"}";

        mvc.perform(put("/api/admin/site").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/admin/site").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/api/admin/site/logo").file(file).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).with(user()).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/site/logo").with(user()).with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(updateSiteName, setSiteLogo, removeSiteLogo);
    }

    @Test
    void unGestorTampocoModificaElSitio() throws Exception {
        mvc.perform(put("/api/admin/site").with(admin()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/site/logo").with(admin()).with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(updateSiteName, removeSiteLogo);
    }

    @Test
    void sinTokenCsrfNoSeModificaNada() throws Exception {
        mvc.perform(put("/api/admin/site").with(superAdmin()).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Acme\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/site/logo").with(superAdmin())).andExpect(status().isForbidden());
        verifyNoInteractions(updateSiteName, removeSiteLogo);
    }

    @Test
    void elAdministradorCambiaElNombre() throws Exception {
        when(updateSiteName.execute(any())).thenReturn(new SiteInfo("Acme", null));

        mvc.perform(put("/api/admin/site").with(superAdmin()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme"));

        var captor = ArgumentCaptor.forClass(UpdateSiteNameCommand.class);
        verify(updateSiteName).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().name()).isEqualTo("Acme");
    }

    @Test
    void unNombreDeMasDeCienCaracteresEs400() throws Exception {
        mvc.perform(put("/api/admin/site").with(superAdmin()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "a".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(updateSiteName);
    }

    @Test
    void elAdministradorSubeYQuitaElLogo() throws Exception {
        when(setSiteLogo.execute(any())).thenReturn(new SiteInfo(null, T));
        when(removeSiteLogo.execute()).thenReturn(new SiteInfo(null, null));
        var file = new MockMultipartFile("file", "logo", "image/png", PNG);

        mvc.perform(multipart("/api/admin/site/logo").file(file).with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).with(superAdmin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasLogo").value(true));

        var captor = ArgumentCaptor.forClass(SetSiteLogoCommand.class);
        verify(setSiteLogo).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().data()).isEqualTo(PNG);

        mvc.perform(delete("/api/admin/site/logo").with(superAdmin()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasLogo").value(false));
    }

    @Test
    void unLogoNoValidoEs422YUnoDemasiadoGrandeEs413() throws Exception {
        var file = new MockMultipartFile("file", "logo", "image/png", PNG);
        when(setSiteLogo.execute(any()))
                .thenThrow(new RuleViolationException("INVALID_LOGO", "No"))
                .thenThrow(new RuleViolationException("LOGO_TOO_LARGE", "Grande"));

        for (int expected : new int[]{422, 413}) {
            mvc.perform(multipart("/api/admin/site/logo").file(file).with(request -> {
                        request.setMethod("PUT");
                        return request;
                    }).with(superAdmin()).with(csrf()))
                    .andExpect(status().is(expected));
        }
    }
}
