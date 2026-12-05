package com.spabila.application.site.usecase;

import com.spabila.domain.shared.error.NotFoundException;
import com.spabila.domain.shared.error.RuleViolationException;
import com.spabila.domain.site.command.SetSiteLogoCommand;
import com.spabila.domain.site.command.UpdateSiteNameCommand;
import com.spabila.domain.site.model.SiteLogo;
import com.spabila.domain.site.port.out.SiteLogoPort;
import com.spabila.domain.site.port.out.SitePort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SiteServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};

    private final SitePort site = mock(SitePort.class);
    private final SiteLogoPort logos = mock(SiteLogoPort.class);

    @Test
    void infoCombinesNameAndLogoDate() {
        when(site.findName()).thenReturn(Optional.of("Acme"));
        when(logos.findUpdatedAt()).thenReturn(Optional.of(NOW));

        var info = new GetSiteInfoService(site, logos).execute();

        assertEquals("Acme", info.name());
        assertTrue(info.hasLogo());
    }

    @Test
    void infoOfAnEmptySiteHasNeitherNameNorLogo() {
        when(site.findName()).thenReturn(Optional.empty());
        when(logos.findUpdatedAt()).thenReturn(Optional.empty());

        var info = new GetSiteInfoService(site, logos).execute();

        assertNull(info.name());
        assertFalse(info.hasLogo());
    }

    @Test
    void updateNameSavesTheTrimmedName() {
        when(logos.findUpdatedAt()).thenReturn(Optional.empty());

        var info = new UpdateSiteNameService(site, logos).execute(new UpdateSiteNameCommand("  Acme  "));

        verify(site).saveName("Acme");
        assertEquals("Acme", info.name());
    }

    @Test
    void updateNameWithBlankRemovesIt() {
        when(logos.findUpdatedAt()).thenReturn(Optional.empty());

        new UpdateSiteNameService(site, logos).execute(new UpdateSiteNameCommand(" "));

        verify(site).saveName(null);
    }

    @Test
    void updateNameRejectsTooLongNamesWithoutSaving() {
        var service = new UpdateSiteNameService(site, logos);

        assertThrows(RuleViolationException.class, () -> service.execute(new UpdateSiteNameCommand("a".repeat(101))));
        verifyNoInteractions(site);
    }

    @Test
    void setLogoSavesTheValidatedLogoWithTheClockDate() {
        when(site.findName()).thenReturn(Optional.of("Acme"));

        var info = new SetSiteLogoService(site, logos, CLOCK).execute(new SetSiteLogoCommand(PNG));

        verify(logos).save(new SiteLogo("image/png", PNG, NOW));
        assertEquals(NOW, info.logoUpdatedAt());
        assertEquals("Acme", info.name());
    }

    @Test
    void setLogoRejectsInvalidContentWithoutSaving() {
        var service = new SetSiteLogoService(site, logos, CLOCK);

        assertThrows(RuleViolationException.class, () -> service.execute(new SetSiteLogoCommand("GIF89a".getBytes())));
        verifyNoInteractions(logos);
    }

    @Test
    void removeLogoDeletesItAndKeepsTheName() {
        when(site.findName()).thenReturn(Optional.of("Acme"));

        var info = new RemoveSiteLogoService(site, logos).execute();

        verify(logos).delete();
        assertFalse(info.hasLogo());
        assertEquals("Acme", info.name());
    }

    @Test
    void getLogoFailsWhenThereIsNone() {
        when(logos.find()).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> new GetSiteLogoService(logos).execute());
    }
}
