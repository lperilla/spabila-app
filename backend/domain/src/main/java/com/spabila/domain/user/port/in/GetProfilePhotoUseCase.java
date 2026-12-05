package com.spabila.domain.user.port.in;

import com.spabila.domain.user.command.GetProfilePhotoQuery;
import com.spabila.domain.user.model.ProfilePhoto;

public interface GetProfilePhotoUseCase {

    /** @throws com.spabila.domain.shared.error.RuleViolationException NOT_OWNER si no es la propia persona ni un administrador */
    ProfilePhoto execute(GetProfilePhotoQuery query);
}
