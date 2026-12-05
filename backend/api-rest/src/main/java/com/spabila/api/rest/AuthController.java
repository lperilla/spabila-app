package com.spabila.api.rest;

import com.spabila.api.rest.security.AppPrincipal;
import com.spabila.domain.user.command.AuthenticateUserCommand;
import com.spabila.domain.user.command.RegisterUserCommand;
import com.spabila.domain.user.model.User;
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

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    record RegisterRequest(@NotBlank @Size(max = 255) String email,
                           @NotBlank @Size(max = 150) String fullName,
                           @NotBlank @Size(max = 72) String password) {
    }

    record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    record MeResponse(long id, String email, String fullName, String role) {

        static MeResponse from(AppPrincipal p) {
            return new MeResponse(p.id(), p.email(), p.fullName(), p.role());
        }
    }

    private final RegisterUserUseCase registerUser;
    private final AuthenticateUserUseCase authenticateUser;
    private final SecurityContextRepository contextRepository;

    AuthController(RegisterUserUseCase registerUser, AuthenticateUserUseCase authenticateUser,
                   SecurityContextRepository contextRepository) {
        this.registerUser = registerUser;
        this.authenticateUser = authenticateUser;
        this.contextRepository = contextRepository;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> register(@Valid @RequestBody RegisterRequest request) {
        registerUser.execute(new RegisterUserCommand(request.email(), request.fullName(), request.password()));
        return Map.of("status", "PENDING");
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
        return MeResponse.from(principal);
    }

    @GetMapping("/me")
    ResponseEntity<MeResponse> me(@AuthenticationPrincipal Object principal) {
        if (principal instanceof AppPrincipal appPrincipal) {
            return ResponseEntity.ok(MeResponse.from(appPrincipal));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
