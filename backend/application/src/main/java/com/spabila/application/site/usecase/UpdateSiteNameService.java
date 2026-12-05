package com.spabila.application.site.usecase;

import com.spabila.domain.site.command.UpdateSiteNameCommand;
import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.model.SiteName;
import com.spabila.domain.site.port.in.UpdateSiteNameUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;

public class UpdateSiteNameService implements UpdateSiteNameUseCase {

    private final SitePort site;
    private final SiteLogoPort logos;

    public UpdateSiteNameService(SitePort site, SiteLogoPort logos) {
        this.site = site;
        this.logos = logos;
    }

    @Override
    public SiteInfo execute(UpdateSiteNameCommand command) {
        String name = SiteName.normalize(command.name());
        site.saveName(name);
        return new SiteInfo(name, logos.findUpdatedAt().orElse(null));
    }
}
