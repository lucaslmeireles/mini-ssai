package br.com.minissai.stitcher;

import br.com.minissai.stitcher.manifest.CueMarkerInjector;
import br.com.minissai.stitcher.manifest.SegmentUrlRewriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CueMarkerInjectorTest {


    private final CueMarkerInjector injector = new CueMarkerInjector(new SegmentUrlRewriter(""));

    @Test
    @DisplayName("janela começa no início do intervalo: CUE-OUT seguido de CUE-OUT-CONT")
    void injectsCueOutAtBreakStart() throws IOException {
        List<String> input = readResource("entrada-120.m3u8");
        List<String> expected = readResource("esperado-120.m3u8");

        List<String> result = injector.inject(input);

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("janela começa no meio do intervalo: CUE-OUT-CONT e depois CUE-IN")
    void injectsContinuationWhenWindowStartsInsideBreak() throws IOException {
        List<String> input = readResource("entrada-125.m3u8");
        List<String> expected = readResource("esperado-125.m3u8");

        List<String> result = injector.inject(input);

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("fora do intervalo: o manifesto volta igual, sem marcadores")
    void leavesManifestUntouchedOutsideBreak() {
        // 140 % 30 = 20 e 141 % 30 = 21: posições sem marcador no ciclo
        List<String> input = List.of(
                "#EXTM3U",
                "#EXT-X-VERSION:3",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:140",
                "#EXTINF:4.000000,",
                "canal140.ts",
                "#EXTINF:4.000000,",
                "canal141.ts");

        List<String> result = injector.inject(input);

        assertThat(result).containsExactlyElementsOf(input);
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