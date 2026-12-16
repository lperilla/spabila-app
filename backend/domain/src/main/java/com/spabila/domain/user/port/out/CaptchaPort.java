package com.spabila.domain.user.port.out;

import java.util.Optional;

/** Comprobación anti-bots (captcha) de los formularios públicos. */
public interface CaptchaPort {

    /** Clave pública del widget; vacía si el captcha está desactivado. */
    Optional<String> siteKey();

    /** Con el captcha desactivado, ningún formulario lo pide. */
    default boolean enabled() {
        return siteKey().isPresent();
    }

    /**
     * Comprueba el token que el navegador obtuvo al resolver el captcha. Falso si falta, es inválido, ya se usó o
     * el servicio de verificación no responde (se falla cerrado).
     */
    boolean verify(String token);
}
