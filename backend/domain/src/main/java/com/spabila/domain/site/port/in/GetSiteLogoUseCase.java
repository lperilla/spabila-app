package com.spabila.domain.site.port.in;

import com.spabila.domain.site.model.SiteLogo;

public interface GetSiteLogoUseCase {

    /** @throws com.spabila.domain.shared.error.NotFoundException si el sitio no tiene logo */
    SiteLogo execute();
}
