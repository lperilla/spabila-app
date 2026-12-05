package com.spabila.api.rest;

import com.spabila.domain.site.command.SetSiteLogoCommand;
import com.spabila.domain.site.command.UpdateSiteNameCommand;
import com.spabila.domain.site.model.SiteInfo;
import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.in.GetSiteInfoUseCase;
import com.spabila.domain.site.port.in.GetSiteLogoUseCase;
import com.spabila.domain.site.port.in.RemoveSiteLogoUseCase;
import com.spabila.domain.site.port.in.SetSiteLogoUseCase;
import com.spabila.domain.site.port.in.UpdateSiteNameUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

/** Identidad del sitio. La lectura es pública (la usan la portada y el acceso); la escritura es solo de administradores. */
@RestController
class SiteController {

    record UpdateSiteNameRequest(@Size(max = 100) String name) {
    }

    /** {@code logoVersion} cambia al cambiar el logo (sirve para la caché). */
    record SiteResponse(String name, boolean hasLogo, Long logoVersion) {

        static SiteResponse from(SiteInfo info) {
            return new SiteResponse(info.name(), info.hasLogo(),
                    info.hasLogo() ? info.logoUpdatedAt().toEpochMilli() : null);
        }
    }

    private final GetSiteInfoUseCase getSiteInfo;
    private final GetSiteLogoUseCase getSiteLogo;
    private final UpdateSiteNameUseCase updateSiteName;
    private final SetSiteLogoUseCase setSiteLogo;
    private final RemoveSiteLogoUseCase removeSiteLogo;

    SiteController(GetSiteInfoUseCase getSiteInfo, GetSiteLogoUseCase getSiteLogo,
                   UpdateSiteNameUseCase updateSiteName, SetSiteLogoUseCase setSiteLogo,
                   RemoveSiteLogoUseCase removeSiteLogo) {
        this.getSiteInfo = getSiteInfo;
        this.getSiteLogo = getSiteLogo;
        this.updateSiteName = updateSiteName;
        this.setSiteLogo = setSiteLogo;
        this.removeSiteLogo = removeSiteLogo;
    }

    @GetMapping("/api/site")
    SiteResponse info() {
        return SiteResponse.from(getSiteInfo.execute());
    }

    @GetMapping("/api/site/logo")
    ResponseEntity<byte[]> logo() {
        SiteLogo logo = getSiteLogo.execute();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .eTag("\"" + logo.updatedAt().toEpochMilli() + "\"")
                .body(logo.data());
    }

    @PutMapping("/api/admin/site")
    SiteResponse updateName(@Valid @RequestBody UpdateSiteNameRequest request) {
        return SiteResponse.from(updateSiteName.execute(new UpdateSiteNameCommand(request.name())));
    }

    @PutMapping(value = "/api/admin/site/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    SiteResponse setLogo(@RequestParam("file") MultipartFile file) throws IOException {
        return SiteResponse.from(setSiteLogo.execute(new SetSiteLogoCommand(file.getBytes())));
    }

    @DeleteMapping("/api/admin/site/logo")
    SiteResponse removeLogo() {
        return SiteResponse.from(removeSiteLogo.execute());
    }
}
