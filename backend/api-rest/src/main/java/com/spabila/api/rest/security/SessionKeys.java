package com.spabila.api.rest.security;

/** Atributos que el adaptador guarda en la sesión HTTP. */
public final class SessionKeys {

    /** {@link java.time.Instant} en que se abrió la sesión (login). */
    public static final String LOGIN_AT = "spabila.loginAt";

    private SessionKeys() {
    }
}
