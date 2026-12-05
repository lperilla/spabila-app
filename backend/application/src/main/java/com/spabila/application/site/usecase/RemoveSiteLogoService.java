package com.spabila.application.site.usecase;

import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.port.in.RemoveSiteLogoUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;

public class RemoveSiteLogoService implements RemoveSiteLogoUseCase {

    private final SitePort site;
    private final SiteLogoPort logos;

    public RemoveSiteLogoService(SitePort site, SiteLogoPort logos) {
        this.site = site;
        this.logos = logos;
    }

    @Override
    public SiteInfo execute() {
        logos.delete();
        return new SiteInfo(site.findName().orElse(null), null);
    }
}
