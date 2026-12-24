package br.com.minissai.ads;

import br.com.minissai.ads.catalog.CampaignProvider;
import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.filters.CampaignFilter;
import br.com.minissai.ads.filters.ChannelFilter;
import br.com.minissai.ads.selection.CampaignSelector;
import br.com.minissai.ads.selection.GreedySelector;
import br.com.minissai.ads.service.AdService;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdServiceTest {

    private final AdRequest request = new AdRequest("canal", UUID.randomUUID(), Duration.ofSeconds(32));
    private final CampaignSelector selector = new GreedySelector();

    @Test
    void devolveSoUmaQuandoDuasDe30sNaoCabemEm32s() {
        var a = campaign("A", 30);
        var b = campaign("B", 30);
        CampaignProvider provider = () -> List.of(a, b);

        var service = new AdService(provider, List.of((c, r) -> true), selector);

        assertThat(service.getAds(request)).containsExactly(a);
    }

    @Test
    void descartaCampanhaRejeitadaPorQualquerFiltro() {
        var a = campaign("A", 10);
        CampaignProvider provider = () -> List.of(a);

        var service = new AdService(provider, List.of((c, r) -> true, (c, r) -> false), selector);

        assertThat(service.getAds(request)).isEmpty();
    }

    @Test
    void campanhaFiltradaNaoOcupaEspacoNaSelecao() {
        var a = campaign("A", 30);
        var b = campaign("B", 30);
        CampaignProvider provider = () -> List.of(a, b);
        CampaignFilter rejeitaA = (c, r) -> !c.id().equals("A");

        var service = new AdService(provider, List.of(rejeitaA), selector);

        assertThat(service.getAds(request)).containsExactly(b);
    }

    @Test
    void campanhaDeOutroCanalNaoApareceNaSelecao() {
        var a = new Campaign("4", new Ad("4", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500, List.of(new AdSegment("url", 12)), Set.of("canal1"));
        var b = new Campaign("4", new Ad("4", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500, List.of(new AdSegment("url", 12)), Set.of("canal2"));
        CampaignProvider provider = () -> List.of(a, b);
        ChannelFilter channelFilter = new ChannelFilter();
        var service = new AdService(provider, List.of(channelFilter), selector);
        assertThat(service.getAds(new AdRequest("canal2", UUID.randomUUID(), Duration.ofSeconds(32)))).containsExactly(b);
    }


    private Campaign campaign(String id, double segundos) {
        return new Campaign(id, new Ad(id, "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500, List.of(new AdSegment("url", segundos)), Set.of("canal1"));
    }
}