package com.spabila.domain.user.port.in;

import com.spabila.domain.shared.vo.PageResult;
import com.spabila.domain.user.model.LoginAttemptSearchCriteria;
import com.spabila.domain.user.model.LoginAttemptStatus;

public interface SearchLoginAttemptsUseCase {

    /** Una página de los accesos con fallos recientes, filtrada y ordenada. */
    PageResult<LoginAttemptStatus> execute(LoginAttemptSearchCriteria criteria);
}
