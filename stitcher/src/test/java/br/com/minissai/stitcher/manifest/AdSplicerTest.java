package br.com.minissai.stitcher.manifest;


import br.com.minissai.stitcher.ads.Ad;
import br.com.minissai.stitcher.ads.AdSegment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class AdSplicerTest {

    private static final double SEGMENT_SECONDS = 4.0;
    private static final int SEGMENTS_PER_AD = 4; // 4 x 4 s = 16 s por anúncio

    private final AdSplicer splicer = new AdSplicer();

    @Test
    @DisplayName("intervalo inteiro na janela: troca os 8 segmentos por dois anúncios, com DISCONTINUITY nas emendas")
    void replacesWholeBreakWithTwoAds() throws IOException {
        List<String> input = readResource("splice-completo-entrada.m3u8");
        List<String> expected = readResource("splice-completo-esperado.m3u8");

        List<String> result = splicer.splice(input, twoAds());

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("janela começa no meio do intervalo: continua o anúncio de onde parou (20s = segmento 5)")
    void continuesAdWhenWindowStartsInsideBreak() throws IOException {
        List<String> input = readResource("splice-meio-entrada.m3u8");
        List<String> expected = readResource("splice-meio-esperado.m3u8");

        List<String> result = splicer.splice(input, twoAds());

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("sem intervalo na janela: o manifesto volta igual")
    void leavesManifestUntouchedWithoutBreak() {
        List<String> input = List.of(
                "#EXTM3U",
                "#EXT-X-VERSION:3",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:140",
                "#EXTINF:4.000000,",
                "canal140.ts",
                "#EXTINF:4.000000,",
                "canal141.ts");

        List<String> result = splicer.splice(input, twoAds());

        assertThat(result).containsExactlyElementsOf(input);
    }

    // Dois anúncios de 16 s, cada um com 4 segmentos de 4 s: juntos cobrem os 32 s do intervalo.
    private List<Ad> twoAds() {
        return List.of(ad("ad1"), ad("ad2"));
    }

    private Ad ad(String id) {
        List<AdSegment> segments = IntStream.range(0, SEGMENTS_PER_AD)
                .mapToObj(i -> new AdSegment(
                        "http://localhost:8000/ads/" + id + "/" + id + "_" + i + ".ts",
                        SEGMENT_SECONDS))
                .toList();
        return new Ad(id, segments);
    }

    // Lê um arquivo de src/test/resources/manifest/ e devolve as linhas.
    private List<String> readResource(String name) throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/manifest/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Arquivo não encontrado no classpath: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }
}