package com.spabila.domain.user.port.in;

import com.spabila.domain.user.model.UserAccess;

public interface GetUserAccessUseCase {

    /** Estado de acceso de la cuenta; {@link UserAccess#NONE} si no existe. */
    UserAccess execute(long userId);
}
