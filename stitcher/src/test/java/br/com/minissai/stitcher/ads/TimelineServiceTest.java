package br.com.minissai.stitcher.ads;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TimelineServiceTest {

    private TimelineService service = new TimelineService();

    @Test
    void marcaOPrimeiroSegmentoDeCadaAnuncio() {
        var ad1 = new Ad("ad1", List.of(new AdSegment("a0", 4), new AdSegment("a1", 4)));
        var ad2 = new Ad("ad2", List.of(new AdSegment("b0", 4), new AdSegment("b1", 4)));

        var timeline = service.createAdBreak(List.of(ad1, ad2));

        assertThat(timeline).extracting(TimelineSegment::startsAd)
                .containsExactly(true, false, true, false);
    }

    @Test
    void chamadasSeguidasNaoSeContaminam() {
        var ad1 = new Ad("ad1", List.of(new AdSegment("a0", 4), new AdSegment("a1", 4)));
        var ad2 = new Ad("ad2", List.of(new AdSegment("b0", 4), new AdSegment("b1", 4)));
        service.createAdBreak(List.of(ad1));
        var segunda = service.createAdBreak(List.of(ad2));

        assertThat(segunda).extracting(s -> s.segment().url())
                .containsExactly("b0", "b1");
    }

    @Test
    void semAnunciosDevolveTimelineVazia() {
        assertThat(service.createAdBreak(List.of())).isEmpty();
    }
}
