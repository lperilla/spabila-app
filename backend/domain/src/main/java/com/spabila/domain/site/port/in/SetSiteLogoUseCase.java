package com.spabila.domain.site.port.in;

import com.spabila.domain.site.command.SetSiteLogoCommand;
import com.spabila.domain.site.model.SiteInfo;

public interface SetSiteLogoUseCase {

    SiteInfo execute(SetSiteLogoCommand command);
}
