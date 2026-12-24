package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.filters.DurationFilter;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DurationFilterTest {

    private final DurationFilter filter = new DurationFilter();

    @Test
    void aceitaCampanhaMenorQueOMaximo() {
        assertTrue(filter.accepts(campaignDe(30), requestComMax()));
    }

    @Test
    void aceitaCampanhaIgualAoMaximo() {
        assertTrue(filter.accepts(campaignDe(32), requestComMax()));
    }

    @Test
    void rejeitaCampanhaMaiorQueOMaximo() {
        assertFalse(filter.accepts(campaignDe(60), requestComMax()));
    }

    private Campaign campaignDe(double segundos) {
        return new Campaign("1", new Ad("1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500, List.of(new AdSegment("url", segundos)),
                Set.of("canal1"));
    }

    private AdRequest requestComMax() {
        return new AdRequest("canal", UUID.randomUUID(), Duration.ofSeconds(32));
    }
}
