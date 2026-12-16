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
import com.spabila.domain.user.command.ChangePasswordCommand;
import com.spabila.domain.user.command.GetProfilePhotoQuery;
import com.spabila.domain.user.command.SetProfilePhotoCommand;
import com.spabila.domain.user.command.UpdateProfileCommand;
import com.spabila.domain.user.model.ProfilePhoto;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.port.in.ChangePasswordUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.GetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.RemoveProfilePhotoUseCase;
import com.spabila.domain.user.port.in.SetProfilePhotoUseCase;
import com.spabila.domain.user.port.in.UpdateProfileUseCase;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ProfileController.class)
@SecurityImport
class ProfileControllerTest extends ApiTestSupport {

    @MockitoBean GetMyProfileUseCase getMyProfile;
    @MockitoBean UpdateProfileUseCase updateProfile;
    @MockitoBean ChangePasswordUseCase changePassword;
    @MockitoBean SetProfilePhotoUseCase setProfilePhoto;
    @MockitoBean RemoveProfilePhotoUseCase removeProfilePhoto;
    @MockitoBean GetProfilePhotoUseCase getProfilePhoto;

    private static final Instant T = Instant.parse("2026-12-05T10:00:00Z");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};

    private static UserProfile profile(Instant photo) {
        return new UserProfile(new User(7L, "u7@example.com", "Ana", Role.USER, UserStatus.ACTIVE, "600", "Jefa"), photo);
    }

    @Test
    void sinSesionTodoEs401() throws Exception {
        mvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/7/photo")).andExpect(status().isUnauthorized());
        verifyNoInteractions(getMyProfile, getProfilePhoto);
    }

    @Test
    void devuelveElPerfilPropioSinContrasena() throws Exception {
        when(getMyProfile.execute(any())).thenReturn(profile(T));

        mvc.perform(get("/api/profile").with(user()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ana"))
                .andExpect(jsonPath("$.phone").value("600"))
                .andExpect(jsonPath("$.jobTitle").value("Jefa"))
                .andExpect(jsonPath("$.hasPhoto").value(true))
                .andExpect(jsonPath("$.photoVersion").value(T.toEpochMilli()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.status").doesNotExist());
    }

    @Test
    void actualizaElPerfilDeQuienEstaEnSesion() throws Exception {
        when(updateProfile.execute(any())).thenReturn(profile(null));

        mvc.perform(put("/api/profile").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ana\",\"phone\":\"600\",\"jobTitle\":\"Jefa\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(false))
                .andExpect(jsonPath("$.photoVersion").doesNotExist());

        var captor = ArgumentCaptor.forClass(UpdateProfileCommand.class);
        verify(updateProfile).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(7L);
    }

    @Test
    void cambiarLaContrasenaRenuevaElAccesoDeLaSesionActual() throws Exception {
        var session = new org.springframework.mock.web.MockHttpSession();
        var before = java.time.Instant.now();

        mvc.perform(put("/api/profile/password").with(user()).with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Actual-1234!\",\"newPassword\":\"Nueva-1234!x\"}"))
                .andExpect(status().isNoContent());

        // Las demás sesiones quedan anteriores al cambio y se cierran; esta se marca como posterior.
        var loginAt = (java.time.Instant) session.getAttribute(com.spabila.api.rest.security.SessionKeys.LOGIN_AT);
        org.assertj.core.api.Assertions.assertThat(loginAt).isAfterOrEqualTo(before);
    }

    @Test
    void elNombreEsObligatorioYLosCamposTienenLimite() throws Exception {
        mvc.perform(put("/api/profile").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/profile").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ana\",\"phone\":\"" + "1".repeat(31) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(updateProfile);
    }

    @Test
    void sinTokenCsrfNoSeModificaNada() throws Exception {
        mvc.perform(put("/api/profile").with(user()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ana\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/profile/photo").with(user())).andExpect(status().isForbidden());
        verifyNoInteractions(updateProfile, removeProfilePhoto);
    }

    @Test
    void cambiaLaContrasenaYNoDevuelveCuerpo() throws Exception {
        mvc.perform(put("/api/profile/password").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Actual-1234!\",\"newPassword\":\"Nueva-1234!x\"}"))
                .andExpect(status().isNoContent());

        var captor = ArgumentCaptor.forClass(ChangePasswordCommand.class);
        verify(changePassword).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(7L);
    }

    @Test
    void unaContrasenaActualIncorrectaEs422ConSuCodigo() throws Exception {
        org.mockito.Mockito.doThrow(new RuleViolationException("WRONG_PASSWORD", "No"))
                .when(changePassword).execute(any());

        mvc.perform(put("/api/profile/password").with(user()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"mala\",\"newPassword\":\"Nueva-1234!x\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
    }

    @Test
    void subeLaFotoComoMultipart() throws Exception {
        when(setProfilePhoto.execute(any())).thenReturn(profile(T));
        var file = new MockMultipartFile("file", "foto.png", "image/png", PNG);

        mvc.perform(multipart("/api/profile/photo").file(file).with(user()).with(csrf())
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(true));

        var captor = ArgumentCaptor.forClass(SetProfilePhotoCommand.class);
        verify(setProfilePhoto).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().data()).isEqualTo(PNG);
    }

    @Test
    void unaFotoRechazadaPorElDominioEs422() throws Exception {
        when(setProfilePhoto.execute(any())).thenThrow(new RuleViolationException("INVALID_PHOTO", "No es imagen"));
        var file = new MockMultipartFile("file", "x.png", "image/png", "texto".getBytes());

        mvc.perform(multipart("/api/profile/photo").file(file).with(user()).with(csrf())
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_PHOTO"));
    }

    @Test
    void sinFicheroEs400() throws Exception {
        mvc.perform(multipart("/api/profile/photo").with(user()).with(csrf())
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(setProfilePhoto);
    }

    @Test
    void quitaLaFoto() throws Exception {
        when(removeProfilePhoto.execute(any())).thenReturn(profile(null));

        mvc.perform(delete("/api/profile/photo").with(user()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(false));
    }

    @Test
    void sirveLaFotoConSuTipoYCachePrivada() throws Exception {
        when(getProfilePhoto.execute(any())).thenReturn(new ProfilePhoto("image/png", PNG, T));

        mvc.perform(get("/api/users/7/photo").with(user()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("private")))
                .andExpect(header().string("ETag", "\"" + T.toEpochMilli() + "\""))
                .andExpect(content().bytes(PNG));

        var captor = ArgumentCaptor.forClass(GetProfilePhotoQuery.class);
        verify(getProfilePhoto).execute(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().requesterId()).isEqualTo(7L);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(7L);
    }

    @Test
    void laFotoDeOtraPersonaEs403() throws Exception {
        when(getProfilePhoto.execute(any())).thenThrow(new RuleViolationException("NOT_OWNER", "No"));

        mvc.perform(get("/api/users/9/photo").with(user()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_OWNER"));
    }

    @Test
    void sinFotoEs404() throws Exception {
        when(getProfilePhoto.execute(any())).thenThrow(new NotFoundException("Photo", 7));

        mvc.perform(get("/api/users/7/photo").with(user())).andExpect(status().isNotFound());
    }
}
