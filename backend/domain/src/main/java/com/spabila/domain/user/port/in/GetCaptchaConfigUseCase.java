package com.spabila.domain.user.port.in;

import java.util.Optional;

public interface GetCaptchaConfigUseCase {

    /** Clave pública del captcha que el formulario de registro debe mostrar; vacía si no hay captcha. */
    Optional<String> execute();
}
