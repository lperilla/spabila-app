package com.spabila.domain.site.port.in;

import com.spabila.domain.site.command.UpdateSiteNameCommand;
import com.spabila.domain.site.model.SiteInfo;

public interface UpdateSiteNameUseCase {

    SiteInfo execute(UpdateSiteNameCommand command);
}
