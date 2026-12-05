package com.spabila.application.site.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.in.GetSiteLogoUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;

public class GetSiteLogoService implements GetSiteLogoUseCase {

    private final SiteLogoPort logos;

    public GetSiteLogoService(SiteLogoPort logos) {
        this.logos = logos;
    }

    @Override
    public SiteLogo execute() {
        return logos.find().orElseThrow(() -> new NotFoundException("SiteLogo", 1));
    }
}
