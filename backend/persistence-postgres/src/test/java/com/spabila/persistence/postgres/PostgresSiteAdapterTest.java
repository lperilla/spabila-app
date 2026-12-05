package com.spabila.persistence.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import com.spabila.domain.site.model.SiteLogo;
import java.time.Instant;
import org.junit.jupiter.api.Test;

@RequiresPostgres
class PostgresSiteAdapterTest extends PostgresTestSupport {

    @Test
    void elNombreSeCreaSeCambiaYSeQuita() {
        assertThat(site.findName()).isEmpty();

        site.saveName("Acme");
        assertThat(site.findName()).contains("Acme");

        site.saveName("Acme S.L.");
        assertThat(site.findName()).contains("Acme S.L.");

        site.saveName(null);
        assertThat(site.findName()).isEmpty();
    }

    @Test
    void elLogoSeCreaSeReemplazaYSeBorra() {
        Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-06T10:00:00Z");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1};
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 2};

        assertThat(siteLogos.find()).isEmpty();
        assertThat(siteLogos.findUpdatedAt()).isEmpty();

        siteLogos.save(SiteLogo.of(png, t1));
        assertThat(siteLogos.find().orElseThrow().contentType()).isEqualTo("image/png");
        assertThat(siteLogos.findUpdatedAt()).contains(t1);

        siteLogos.save(SiteLogo.of(jpg, t2));
        assertThat(siteLogos.find().orElseThrow()).isEqualTo(SiteLogo.of(jpg, t2));
        assertThat(siteLogos.findUpdatedAt()).contains(t2);

        siteLogos.delete();
        assertThat(siteLogos.find()).isEmpty();
        siteLogos.delete();
    }
}
