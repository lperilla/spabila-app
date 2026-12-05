package com.spabila.api.rest.security;

import com.spabila.domain.user.port.in.IsUserActiveUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Una sesión abierta no sobrevive a un bloqueo: en cada petición se comprueba que el usuario
 * sigue existiendo y activo, y si no se invalida la sesión. Una consulta por petición es asumible aquí.
 * No es un bean: se registra solo en la cadena de seguridad.
 */
class ActiveUserFilter extends OncePerRequestFilter {

    private final IsUserActiveUseCase isUserActive;

    ActiveUserFilter(IsUserActiveUseCase isUserActive) {
        this.isUserActive = isUserActive;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppPrincipal principal
                && !isUserActive.execute(principal.id())) {
            SecurityContextHolder.clearContext();
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
        }
        chain.doFilter(request, response);
    }
}
