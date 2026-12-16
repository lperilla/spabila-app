package com.spabila.api.rest.security;

import com.spabila.domain.user.port.in.GetUserAccessUseCase;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.time.Clock;

/**
 * Seguridad web del adaptador REST. No autentica con Spring Security: el login es un caso de uso del dominio
 * (AuthenticateUserUseCase) y el controlador solo abre la sesión HTTP con el resultado.
 */
@Configuration
class SecurityConfig {

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Sesión por cookie (HttpOnly) + CSRF con patrón "double submit" para la SPA: Spring escribe la cookie
     * XSRF-TOKEN (legible por JS) y el frontend la devuelve en la cabecera X-XSRF-TOKEN.
     */
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository contextRepository,
                                    GetUserAccessUseCase getUserAccess,
                                    ObjectProvider<Clock> clock) throws Exception {
        return http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .securityContext(context -> context.securityContextRepository(contextRepository))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler())
                        .deleteCookies("JSESSIONID"))
                .authorizeHttpRequests(auth -> auth
                        // sendError() reenvía a /error: sin esto, un 403 (CSRF, rol) acabaría convertido en 401.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/me", "/api/auth/captcha").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/site", "/api/site/logo").permitAll()
                        // Solo el superadministrador: seguridad, identidad del sitio, y eliminar, restablecer o cambiar el rol de cuentas.
                        .requestMatchers("/api/admin/security", "/api/admin/security/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/admin/site", "/api/admin/site/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/admin/notifications", "/api/admin/notifications/**").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/admin/users/*").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/admin/users/*/password-reset", "/api/admin/users/*/role")
                        .hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .addFilterBefore(new ActiveUserFilter(getUserAccess, clock.getIfAvailable(Clock::systemUTC)), AuthorizationFilter.class)
                .build();
    }
}
