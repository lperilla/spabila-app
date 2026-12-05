package com.spabila.api.rest.security;

import com.spabila.domain.user.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.Serializable;
import java.util.List;

/** Usuario autenticado en la sesión HTTP. Serializable porque Tomcat puede persistir sesiones al reiniciar. */
public record AppPrincipal(long id, String email, String fullName, String role) implements Serializable {

    public static AppPrincipal from(User user) {
        return new AppPrincipal(user.id(), user.email(), user.fullName(), user.role().name());
    }

    public List<GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
