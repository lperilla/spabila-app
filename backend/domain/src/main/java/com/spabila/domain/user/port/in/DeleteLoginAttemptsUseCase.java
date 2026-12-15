package com.spabila.domain.user.port.in;

import com.spabila.domain.user.model.LoginAttemptSearchCriteria;

public interface DeleteLoginAttemptsUseCase {

    /**
     * Olvida los fallos de todos los correos que cumplen los criterios (sin paginar), lo que levanta sus bloqueos.
     *
     * @return cuántos registros se borraron
     */
    int execute(LoginAttemptSearchCriteria criteria);
}
