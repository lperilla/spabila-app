package com.spabila.config;

import com.spabila.application.site.usecase.GetSiteInfoService;
import com.spabila.application.site.usecase.GetSiteLogoService;
import com.spabila.application.site.usecase.RemoveSiteLogoService;
import com.spabila.application.site.usecase.SetSiteLogoService;
import com.spabila.application.site.usecase.UpdateSiteNameService;
import com.spabila.domain.site.port.in.GetSiteInfoUseCase;
import com.spabila.domain.site.port.in.GetSiteLogoUseCase;
import com.spabila.domain.site.port.in.RemoveSiteLogoUseCase;
import com.spabila.domain.site.port.in.SetSiteLogoUseCase;
import com.spabila.domain.site.port.in.UpdateSiteNameUseCase;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class SiteUseCaseConfig {

    @Bean
    GetSiteInfoUseCase getSiteInfo(SitePort site, SiteLogoPort logos) {
        return new GetSiteInfoService(site, logos);
    }

    @Bean
    GetSiteLogoUseCase getSiteLogo(SiteLogoPort logos) {
        return new GetSiteLogoService(logos);
    }

    @Bean
    UpdateSiteNameUseCase updateSiteName(SitePort site, SiteLogoPort logos) {
        return new UpdateSiteNameService(site, logos);
    }

    @Bean
    SetSiteLogoUseCase setSiteLogo(SitePort site, SiteLogoPort logos, Clock clock) {
        return new SetSiteLogoService(site, logos, clock);
    }

    @Bean
    RemoveSiteLogoUseCase removeSiteLogo(SitePort site, SiteLogoPort logos) {
        return new RemoveSiteLogoService(site, logos);
    }
}
