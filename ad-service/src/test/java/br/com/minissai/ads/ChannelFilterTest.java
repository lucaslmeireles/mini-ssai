package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.filters.ChannelFilter;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class ChannelFilterTest {

    ChannelFilter filter = new ChannelFilter();
    UUID viewerId = UUID.randomUUID();
    @Test
    void campanhaSemRestricaoDeCanalAceitaQualquerCanal() {
        var campaign = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("url", 4.0)),
                Set.of());
        boolean result = filter.accepts(campaign, new AdRequest("canal1", viewerId, Duration.ofSeconds(32)));
        assertThat(result).isTrue();
    }

    @Test
    void campanhaAceitaOCanalQuandoEleEstaNaLista() {
        var campaign = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("url", 4.0)),
                Set.of("canal1"));
        boolean result = filter.accepts(campaign, new AdRequest("canal1", viewerId, Duration.ofSeconds(32)));
        assertThat(result).isTrue();
    }

    @Test
    void campanhaRejeitaOCanalQuandoEleNaoEstaNaLista() {
        var campaign = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("url", 4.0)),
                Set.of("canal1", "canal2"));
        boolean result = filter.accepts(campaign, new AdRequest("canal3", viewerId, Duration.ofSeconds(32)));
        assertThat(result).isFalse();
    }

    @Test
    void campanhaComVariosCanaisAceitaCadaUmDeles() {
        var campaign = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("url", 4.0)),
                Set.of("canal1", "canal2"));
        boolean result = filter.accepts(campaign, new AdRequest("canal2", viewerId, Duration.ofSeconds(32)));
        boolean result2 = filter.accepts(campaign, new AdRequest("canal1", viewerId, Duration.ofSeconds(32)));
        assertThat(result).isTrue();
        assertThat(result2).isTrue();
    }

    @Test
    void comparacaoDeCanalDistingueMaiusculasDeMinusculas() {
        var campaign = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("url", 4.0)),
                Set.of("canal1"));
        boolean result = filter.accepts(campaign, new AdRequest("Canal1", viewerId, Duration.ofSeconds(32)));
        boolean result2 = filter.accepts(campaign, new AdRequest("canal1", viewerId, Duration.ofSeconds(32)));
        assertThat(result).isFalse();
        assertThat(result2).isTrue();
    }
}
