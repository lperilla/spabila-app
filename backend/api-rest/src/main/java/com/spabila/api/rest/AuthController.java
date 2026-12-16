package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.api.rest.security.SessionKeys;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.command.GetMyProfileQuery;
import com.spabila.domain.user.model.User;
import com.spabila.domain.user.model.UserProfile;
import com.spabila.domain.user.port.in.GetCaptchaConfigUseCase;
import com.spabila.domain.user.port.in.GetMyProfileUseCase;
import com.spabila.domain.user.port.in.AuthenticateUserUseCase;
import com.spabila.domain.user.port.in.RegisterUserUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    record RegisterRequest(@NotBlank @Size(max = 255) String email,
                           @NotBlank @Size(max = 150) String fullName,
                           @NotBlank @Size(max = 72) String password,
                           @Size(max = 2048) String captchaToken) {
    }

    /** {@code siteKey} es pública (va en el HTML del widget); nula si el captcha está desactivado. */
    record CaptchaResponse(boolean enabled, String siteKey) {
    }

    record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    record MeResponse(long id, String email, String fullName, String role, boolean hasPhoto, Long photoVersion,
                      boolean mustChangePassword) {

        static MeResponse from(UserProfile profile) {
            var user = profile.user();
            return new MeResponse(user.id(), user.email(), user.fullName(), user.role().name(), profile.hasPhoto(),
                    profile.hasPhoto() ? profile.photoUpdatedAt().toEpochMilli() : null,
                    user.mustChangePassword());
        }
    }

    private final RegisterUserUseCase registerUser;
    private final AuthenticateUserUseCase authenticateUser;
    private final GetMyProfileUseCase getMyProfile;
    private final GetCaptchaConfigUseCase getCaptchaConfig;
    private final SecurityContextRepository contextRepository;

    AuthController(RegisterUserUseCase registerUser, AuthenticateUserUseCase authenticateUser,
                   GetMyProfileUseCase getMyProfile, GetCaptchaConfigUseCase getCaptchaConfig,
                   SecurityContextRepository contextRepository) {
        this.registerUser = registerUser;
        this.authenticateUser = authenticateUser;
        this.getMyProfile = getMyProfile;
        this.getCaptchaConfig = getCaptchaConfig;
        this.contextRepository = contextRepository;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> register(@Valid @RequestBody RegisterRequest request) {
        registerUser.execute(new RegisterUserCommand(request.email(), request.fullName(), request.password(),
                request.captchaToken()));
        return Map.of("status", "PENDING");
    }

    @GetMapping("/captcha")
    CaptchaResponse captcha() {
        var siteKey = getCaptchaConfig.execute();
        return new CaptchaResponse(siteKey.isPresent(), siteKey.orElse(null));
    }

    @PostMapping("/login")
    MeResponse login(@Valid @RequestBody LoginRequest request,
                     HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        User user = authenticateUser.execute(new AuthenticateUserCommand(request.email(), request.password()));

        AppPrincipal principal = AppPrincipal.from(user);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                principal.authorities());

        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId(); // evita la fijación de sesión
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, httpRequest, httpResponse);
        // Cuándo empezó la sesión: un restablecimiento posterior de la contraseña la cierra (ActiveUserFilter).
        httpRequest.getSession().setAttribute(SessionKeys.LOGIN_AT, Instant.now());
        return MeResponse.from(getMyProfile.execute(new GetMyProfileQuery(user.id())));
    }

    @GetMapping("/me")
    ResponseEntity<MeResponse> me(@AuthenticationPrincipal Object principal) {
        if (principal instanceof AppPrincipal appPrincipal) {
            // Se lee del dominio y no de la sesión: el nombre y la foto pueden haber cambiado desde el login.
            return ResponseEntity.ok(MeResponse.from(getMyProfile.execute(new GetMyProfileQuery(appPrincipal.id()))));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
