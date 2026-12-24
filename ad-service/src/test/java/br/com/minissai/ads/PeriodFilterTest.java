package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.filters.PeriodFilter;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PeriodFilterTest {


    private final Clock clock =
            Clock.fixed(Instant.parse("2026-11-11T12:00:00Z"), ZoneOffset.UTC);

    private final PeriodFilter filter = new PeriodFilter(clock);
    private final AdRequest request = new AdRequest("canal", UUID.randomUUID(), Duration.ofSeconds(32));

    @Test
    void rejeitaCampanhaJaEncerrada() {
        Campaign c = campaign("2026-11-01T00:00", "2026-11-10T00:00");
        assertFalse(filter.accepts(c, request));
    }

    @Test
    void rejeitaCampanhaQueAindaNaoComecou() {
        Campaign c = campaign("2026-11-12T00:00", "2026-11-20T00:00");
        assertFalse(filter.accepts(c, request));
    }

    @Test
    void aceitaCampanhaDentroDoPeriodo() {
        Campaign c = campaign("2026-11-01T00:00", "2026-11-20T00:00");
        assertTrue(filter.accepts(c, request));
    }

    // helper para não repetir a montagem em cada teste
    private Campaign campaign(String start, String end) {
        return new Campaign("1", new Ad("1", "Teste"),
                LocalDateTime.parse(start), LocalDateTime.parse(end),
                1500, List.of(), Set.of("canal1"));
    }
}