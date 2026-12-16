package com.spabila.api.rest.security;

import com.spabila.domain.user.model.UserAccess;
import com.spabila.domain.user.port.in.GetUserAccessUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * Una sesión abierta no sobrevive a un bloqueo, a un borrado ni a un restablecimiento de contraseña: en cada
 * petición se comprueba que el usuario sigue existiendo y activo, y que la sesión es posterior al último
 * restablecimiento o cambio de contraseña y no ha superado su vida máxima ({@link #MAX_SESSION_AGE}, aunque se siga
 * usando; la caducidad por inactividad la aplica el contenedor de servlets); si no, se invalida. Mientras la contraseña sea temporal solo se permite cambiarla.
 * Una consulta por petición es asumible aquí. No es un bean: se registra solo en la cadena de seguridad.
 */
class ActiveUserFilter extends OncePerRequestFilter {

    /** Lo único que puede hacer quien debe cambiar su contraseña temporal. */
    private static final Set<String> ALLOWED_WHEN_PASSWORD_MUST_CHANGE = Set.of(
            "GET /api/auth/me", "POST /api/auth/logout", "PUT /api/profile/password",
            "GET /api/site", "GET /api/site/logo");

    /** Vida máxima de una sesión desde el acceso: pasado este tiempo hay que volver a entrar. */
    static final Duration MAX_SESSION_AGE = Duration.ofHours(12);

    private final GetUserAccessUseCase getUserAccess;
    private final Clock clock;

    ActiveUserFilter(GetUserAccessUseCase getUserAccess, Clock clock) {
        this.getUserAccess = getUserAccess;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppPrincipal principal) {
            UserAccess access = getUserAccess.execute(principal.id());
            if (!access.active() || sessionPredates(request, access) || sessionTooOld(request)) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            } else {
                refreshRole(principal, access);
                if (access.mustChangePassword() && !isAllowedWhenPasswordMustChange(request)) {
                    passwordChangeRequired(response);
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    /** Si el rol cambió desde que se abrió la sesión (p. ej. un gestor degradado), vale el actual en esta petición. */
    private static void refreshRole(AppPrincipal principal, UserAccess access) {
        if (access.role() == null || access.role().name().equals(principal.role())) {
            return;
        }
        var current = new AppPrincipal(principal.id(), principal.email(), principal.fullName(), access.role().name());
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(current, null,
                current.authorities()));
        SecurityContextHolder.setContext(context);
    }

    private static boolean sessionPredates(HttpServletRequest request, UserAccess access) {
        if (access.credentialsResetAt() == null) {
            return false;
        }
        HttpSession session = request.getSession(false);
        Object loginAt = session == null ? null : session.getAttribute(SessionKeys.LOGIN_AT);
        return !(loginAt instanceof Instant at) || at.isBefore(access.credentialsResetAt());
    }

    /** Sin marca de acceso (sesión anterior a esta regla) no se puede saber su edad: vale hasta que caduque por inactividad. */
    private boolean sessionTooOld(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object loginAt = session == null ? null : session.getAttribute(SessionKeys.LOGIN_AT);
        return loginAt instanceof Instant at && at.plus(MAX_SESSION_AGE).isBefore(clock.instant());
    }

    private static boolean isAllowedWhenPasswordMustChange(HttpServletRequest request) {
        return ALLOWED_WHEN_PASSWORD_MUST_CHANGE.contains(request.getMethod() + " " + request.getRequestURI());
    }

    private static void passwordChangeRequired(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Forbidden\",\"status\":403,"
                + "\"detail\":\"Debes cambiar tu contraseña temporal antes de continuar\","
                + "\"code\":\"PASSWORD_CHANGE_REQUIRED\"}");
    }
}
