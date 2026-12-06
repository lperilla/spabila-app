package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.ResetUserPasswordCommand;

public interface ResetUserPasswordUseCase {

    /**
     * Fija una contraseña temporal que la persona deberá cambiar al entrar, y cierra sus sesiones abiertas.
     * No se puede restablecer la propia cuenta ni la de un administrador.
     *
     * @return la contraseña temporal: es la única vez que se conoce
     */
    String execute(ResetUserPasswordCommand command);
}
