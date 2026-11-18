package br.com.minissai.stitcher.ads;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TimelineServiceTest {

    private TimelineService service = new TimelineService();

    @Test
    void listaVaziaDeAnunciosDevolveTimelineVazia() {
        List<TimelineSegment> timeline = service.createAdBreak(new ArrayList<>());
        assertThat(timeline).isEmpty();
    }

    @Test
    void umAnuncioComUmSegmentoGeraUmSegmentoQueComecaOAnuncio() {
        Ad adOne = new Ad("only_one", List.of(new AdSegment("one", 4)));
        List<TimelineSegment> timeline = service.createAdBreak(List.of(adOne));
        assertThat(timeline).hasSize(1);
        assertThat(timeline.getFirst().startsAd()).isTrue();
    }

    @Test
    void soOPrimeiroSegmentoDeUmAnuncioTemStartsAd() {
        Ad adOne = new Ad("only_one", createAdSegments("only_one", 5));
        List<TimelineSegment> timeline = service.createAdBreak(List.of(adOne));
        assertThat(timeline).hasSize(5);
        assertThat(timeline).extracting(TimelineSegment::startsAd)
                .containsExactly(true, false, false, false, false);
    }

    @Test
    void cadaAnuncioMarcaOSeuPrimeiroSegmentoComoInicio() {
        Ad adOne = new Ad("only_one", createAdSegments("only_one", 5));
        Ad adTwo = new Ad("only_two", createAdSegments("only_two", 5));
        List<TimelineSegment> timeline = service.createAdBreak(List.of(adOne, adTwo));
        assertThat(timeline).extracting(TimelineSegment::startsAd).containsExactly(true, false, false, false, false, true, false, false, false, false);
    }

    @Test
    void timelineMantemAOrdemDosAnunciosEDosSegmentos() {
        Ad adOne = new Ad("only_one", createAdSegments("one", 3));
        Ad adTwo = new Ad("only_two", createAdSegments("two",3));
        List<TimelineSegment> timeline = service.createAdBreak(List.of(adTwo, adOne));
        assertThat(timeline)
                .extracting(t -> t.segment().url())
                .containsExactly("two_0.ts", "two_1.ts", "two_2.ts", "one_0.ts", "one_1.ts", "one_2.ts");
    }

    @Test
    void chamadasSeguidasNaoSeContaminam() {
        Ad adOne = new Ad("only_one", createAdSegments("one", 3));
        Ad adTwo = new Ad("only_two", createAdSegments("two", 2));

        service.createAdBreak(List.of(adOne));
        List<TimelineSegment> segunda = service.createAdBreak(List.of(adTwo));

        assertThat(segunda)
                .extracting(t -> t.segment().url())
                .containsExactly("two_0.ts", "two_1.ts");
    }

    private List<AdSegment> createAdSegments(String adId, int quantity){
        List <AdSegment> segments = new ArrayList<>();
        for (int i = 0; i < quantity; i++) {
            segments.add(new AdSegment(adId + "_" + i + ".ts", 4));
        }
        return  segments;
    }

}
