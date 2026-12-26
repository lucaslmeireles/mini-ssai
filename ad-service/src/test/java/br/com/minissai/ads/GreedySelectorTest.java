package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.selection.GreedySelector;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class GreedySelectorTest {

    private  final GreedySelector selector = new GreedySelector();

    @Test
    public void semCandidatosViaveisRetornaListaVazia() {
        var c = List.of(campaignComSegmentos(new AdSegment("a", 3.5), new AdSegment("b", 4)));
        assertThat(selector.select(c, Duration.ofSeconds(2))).isEmpty();
    }

    @Test
    public void semCandidatosRetornaVazio() {
        assertThat(selector.select(List.of(), Duration.ofSeconds(32))).isEmpty();
    }

    @Test
    public void retornaUmaCamapanhaQuandoDuasEstouramOLimite() {
        var c = List.of(campaignComSegmentos(new AdSegment("a", 15), new AdSegment("b", 15)),campaignComSegmentos(new AdSegment("c", 15), new AdSegment("d", 15)));
        assertThat(selector.select(c, Duration.ofSeconds(32))).isEqualTo(List.of(campaignComSegmentos(new AdSegment("a", 15), new AdSegment("b", 15))));
    }

    @Test
    public void retornamDuasCampanhaqueAtingemOLimite(){
        var c = List.of(campaignComSegmentos(new AdSegment("a", 8), new AdSegment("b", 8)),campaignComSegmentos(new AdSegment("c", 8), new AdSegment("d", 8)));
        assertThat(selector.select(c, Duration.ofSeconds(32))).isEqualTo(c) ;
    }

    @Test
    public void retornamUmaCampanhaQueNaoAtingeOLimite(){
        var c = List.of(campaignComSegmentos(new AdSegment("a", 8), new AdSegment("b", 8)));
        assertThat(selector.select(c, Duration.ofSeconds(20))).isEqualTo(c) ;
    }

    @Test
    void pulaCandidataQueNaoCabeEContinuaProcurando() {
        var a = campaignComSegmentos(new AdSegment("a", 30));
        var b = campaignComSegmentos(new AdSegment("a", 40));
        var c = campaignComSegmentos(new AdSegment("a", 2));

        assertThat(selector.select(List.of(a, b, c), Duration.ofSeconds(32)))
                .containsExactly(a, c);
    }

    @Test
    void todaCampanhaQueCabePodeSerEscolhida() {
        var a = campaignComSegmentos(new AdSegment("a", 30));
        var b = campaignComSegmentos(new AdSegment("a", 32));
        var c = campaignComSegmentos(new AdSegment("a", 2));
        Set<Campaign> campaings = new HashSet<>();
        for (int i =0 ; i < 10; i++) {
            selector.select(List.of(a, b, c), Duration.ofSeconds(32)).forEach(camapin -> campaings.add(camapin));
        }

        assertThat(campaings).contains(a,b,c);
    }

    @Test
    void nuncaUltrapassaADuracaoMaxima() {
        var a = campaignComSegmentos(new AdSegment("a", 30));
        var b = campaignComSegmentos(new AdSegment("a", 40));
        var c = campaignComSegmentos(new AdSegment("a", 2));
        Set<Campaign> campaings = new HashSet<>();
        for (int i =0 ; i < 10; i++) {
            selector.select(List.of(a, b, c), Duration.ofSeconds(32)).forEach(camapin -> campaings.add(camapin));
        }

        assertThat(campaings).contains(a,c);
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
