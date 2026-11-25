package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class CampaignTest {

    @Test
    void duracaoESomaDosSegmentos() {
        var c = campaignComSegmentos(new AdSegment("a", 15), new AdSegment("b", 15));
        assertEquals(Duration.ofSeconds(30), c.duration());
    }

    @Test
    void duracaoSemSegmentosEZero() {
        assertEquals(Duration.ZERO, campaignComSegmentos().duration());
    }

    @Test
    void duracaoComSegmentoFracionado() {
        var c = campaignComSegmentos(new AdSegment("a", 3.5), new AdSegment("b", 4));
        assertEquals(Duration.ofMillis(7500), c.duration());
    }

    @Test
    void canaisPermitidosImutavel() {
        var c = campaignComSegmentos(new AdSegment("a", 3.5), new AdSegment("b", 4));
        assertThatThrownBy(() -> c.allowedChannels().add("Teste")).hasCauseInstanceOf(UnsupportedOperationException.class);
    }


    @Test
    void semCanalRetornaListaVazia() {
        var c = new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("a", 15)),
                Set.of()
        );
        assertThat(c.allowedChannels()).isEmpty();
    }

    private Campaign campaignComSegmentos(AdSegment... segments) {
        return new Campaign(
                "1",
                new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(segments),
                Set.of("canal1")
        );
    }
}