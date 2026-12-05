package com.spabila.application.site.usecase;

import com.spabila.domain.site.command.SetSiteLogoCommand;
import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.in.SetSiteLogoUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;

import java.time.Clock;

public class SetSiteLogoService implements SetSiteLogoUseCase {

    private final SitePort site;
    private final SiteLogoPort logos;
    private final Clock clock;

    public SetSiteLogoService(SitePort site, SiteLogoPort logos, Clock clock) {
        this.site = site;
        this.logos = logos;
        this.clock = clock;
    }

    @Override
    public SiteInfo execute(SetSiteLogoCommand command) {
        var logo = SiteLogo.of(command.data(), clock.instant());
        logos.save(logo);
        return new SiteInfo(site.findName().orElse(null), logo.updatedAt());
    }
}
