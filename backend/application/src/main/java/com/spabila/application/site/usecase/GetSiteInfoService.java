package com.spabila.application.site.usecase;

import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.port.in.GetSiteInfoUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;

public class GetSiteInfoService implements GetSiteInfoUseCase {

    private final SitePort site;
    private final SiteLogoPort logos;

    public GetSiteInfoService(SitePort site, SiteLogoPort logos) {
        this.site = site;
        this.logos = logos;
    }

    @Override
    public SiteInfo execute() {
        return new SiteInfo(site.findName().orElse(null), logos.findUpdatedAt().orElse(null));
    }
}
