package com.spabila.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spabila.api.rest.security.SecurityImport;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.shared.error.TooManyAttemptsException;
import java.time.Duration;
import com.spabila.domain.user.model.Role;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserStatus;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.in.GetCaptchaConfigUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AuthController.class)
@SecurityImport
class AuthControllerTest extends ApiTestSupport {

    @MockitoBean RegisterUserUseCase registerUser;
    @MockitoBean AuthenticateUserUseCase authenticateUser;
    @MockitoBean GetMyProfileUseCase getMyProfile;
    @MockitoBean GetCaptchaConfigUseCase getCaptchaConfig;

    @BeforeEach
    void profileOfAna() {
        when(getMyProfile.execute(any())).thenReturn(
                new UserProfile(new User(4L, "ana@example.com", "Ana", Role.USER, UserStatus.ACTIVE), null));
    }

    private static final String LOGIN = "{\"email\":\"ana@example.com\",\"password\":\"secreta\"}";

    @Test
    void elRegistroDejaLaCuentaPendiente() throws Exception {
        when(registerUser.execute(any())).thenReturn(new User(1L, "ana@example.com", "Ana", Role.USER, UserStatus.PENDING));

        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"fullName\":\"Ana\",\"password\":\"Secreta-123!x\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void elRegistroPasaElTokenDelCaptchaAlCasoDeUso() throws Exception {
        when(registerUser.execute(any())).thenReturn(new User(1L, "ana@example.com", "Ana", Role.USER, UserStatus.PENDING));

        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"fullName\":\"Ana\",\"password\":\"Secreta-123!x\",\"captchaToken\":\"tok\"}"))
                .andExpect(status().isCreated());

        var command = org.mockito.ArgumentCaptor.forClass(com.spabila.domain.user.command.RegisterUserCommand.class);
        org.mockito.Mockito.verify(registerUser).execute(command.capture());
        org.junit.jupiter.api.Assertions.assertEquals("tok", command.getValue().captchaToken());
    }

    @Test
    void unCaptchaFallidoEs422ConSuCodigo() throws Exception {
        when(registerUser.execute(any())).thenThrow(new RuleViolationException("CAPTCHA_FAILED", "No se pudo comprobar"));

        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"fullName\":\"Ana\",\"password\":\"Secreta-123!x\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CAPTCHA_FAILED"));
    }

    @Test
    void laConfiguracionDelCaptchaEsPublicaYSoloLlevaLaClavePublica() throws Exception {
        when(getCaptchaConfig.execute()).thenReturn(java.util.Optional.of("clave-publica"));

        mvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.siteKey").value("clave-publica"));
    }

    @Test
    void sinCaptchaLaConfiguracionLoIndica() throws Exception {
        when(getCaptchaConfig.execute()).thenReturn(java.util.Optional.empty());

        mvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void elRegistroExigeTodosLosCampos() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"fullName\":\"\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registerUser);
    }

    @Test
    void unCorreoYaRegistradoEs409() throws Exception {
        when(registerUser.execute(any())).thenThrow(new RuleViolationException("EMAIL_TAKEN", "Ya existe"));

        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"fullName\":\"Ana\",\"password\":\"Secreta-123!x\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void elLoginAbreSesionYMeDevuelveAlUsuario() throws Exception {
        when(authenticateUser.execute(any())).thenReturn(new User(4L, "ana@example.com", "Ana", Role.USER, UserStatus.ACTIVE));
        var session = new MockHttpSession();

        mvc.perform(post("/api/auth/login").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"));
    }

    @Test
    void demasiadosIntentosEs429ConRetryAfterYNoAbreSesion() throws Exception {
        when(authenticateUser.execute(any())).thenThrow(new TooManyAttemptsException(Duration.ofMinutes(15)));
        var session = new MockHttpSession();

        mvc.perform(post("/api/auth/login").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void unaContrasenaIncorrectaEs401YNoAbreSesion() throws Exception {
        when(authenticateUser.execute(any())).thenThrow(new RuleViolationException("BAD_CREDENTIALS", "Incorrecto"));
        var session = new MockHttpSession();

        mvc.perform(post("/api/auth/login").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void sinSesionMeResponde401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void elLoginSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isForbidden());
    }

    @Test
    void salirCierraLaSesion() throws Exception {
        var session = new MockHttpSession();
        when(authenticateUser.execute(any())).thenReturn(new User(4L, "ana@example.com", "Ana", Role.USER, UserStatus.ACTIVE));
        mvc.perform(post("/api/auth/login").with(csrf()).session(session)
                .contentType(MediaType.APPLICATION_JSON).content(LOGIN)).andExpect(status().isOk());

        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }
}
