package br.com.minissai.stitcher;

import br.com.minissai.stitcher.manifest.SegmentUrlRewriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SegmentUrlRewriterTest {

    private static final String ORIGIN = "http://localhost:8000";

    // Teste puro: a origem vai pelo construtor, sem Spring.
    private final SegmentUrlRewriter rewriter = new SegmentUrlRewriter(ORIGIN);

    // ---------- rewrite(String): uma linha ----------

    @Test
    @DisplayName("segmento relativo ganha a URL da origem")
    void prefixesRelativeSegmentWithOrigin() {
        assertThat(rewriter.rewrite("canal120.ts"))
                .isEqualTo("http://localhost:8000/canal120.ts");
    }

    @Test
    @DisplayName("URL http já absoluta não muda")
    void keepsAbsoluteHttpUrl() {
        assertThat(rewriter.rewrite("http://outro.com/ads/a.ts"))
                .isEqualTo("http://outro.com/ads/a.ts");
    }

    @Test
    @DisplayName("URL https já absoluta não muda")
    void keepsAbsoluteHttpsUrl() {
        assertThat(rewriter.rewrite("https://cdn.exemplo.com/a.ts"))
                .isEqualTo("https://cdn.exemplo.com/a.ts");
    }

    @Test
    @DisplayName("linha em branco volta em branco")
    void keepsBlankLine() {
        assertThat(rewriter.rewrite("")).isEqualTo("");
    }

    @Test
    @DisplayName("origem configurada com barra final não gera '//' na URL")
    void doesNotDoubleSlashWhenOriginEndsWithSlash() {
        SegmentUrlRewriter withSlash = new SegmentUrlRewriter(ORIGIN + "/");

        assertThat(withSlash.rewrite("canal120.ts"))
                .isEqualTo("http://localhost:8000/canal120.ts");
    }

    @Test
    @DisplayName("arquivo relativo que só começa com 'http' no nome ainda é prefixado")
    void prefixesRelativeFileWhoseNameStartsWithHttp() {
        assertThat(rewriter.rewrite("httpstream.ts"))
                .isEqualTo("http://localhost:8000/httpstream.ts");
    }

    // ---------- rewriteAll(List): o manifesto inteiro ----------

    @Test
    @DisplayName("rewriteAll: tags passam intactas e só as linhas de segmento ganham a origem")
    void rewriteAllRewritesOnlySegmentLines() {
        List<String> input = List.of(
                "#EXTM3U",
                "#EXT-X-VERSION:3",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:120",
                "#EXTINF:4.000000,",
                "canal120.ts",
                "#EXTINF:4.000000,",
                "canal121.ts");

        List<String> expected = List.of(
                "#EXTM3U",
                "#EXT-X-VERSION:3",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:120",
                "#EXTINF:4.000000,",
                "http://localhost:8000/canal120.ts",
                "#EXTINF:4.000000,",
                "http://localhost:8000/canal121.ts");

        assertThat(rewriter.rewriteAll(input)).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("rewriteAll: segmentos de anúncio (já absolutos) ficam como estão e os do programa são reescritos")
    void rewriteAllKeepsAdUrlsAndRewritesProgramSegments() {
        List<String> input = List.of(
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_0.ts",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "canal128.ts");

        List<String> expected = List.of(
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_0.ts",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "http://localhost:8000/canal128.ts");

        assertThat(rewriter.rewriteAll(input)).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("rewriteAll: linha em branco é preservada")
    void rewriteAllKeepsBlankLines() {
        List<String> input = List.of("#EXTM3U", "", "canal120.ts");

        List<String> result = rewriter.rewriteAll(input);

        assertThat(result).containsExactly("#EXTM3U", "", "http://localhost:8000/canal120.ts");
    }

    @Test
    @DisplayName("rewriteAll: devolve uma lista nova e não mexe na de entrada")
    void rewriteAllReturnsNewListWithoutChangingInput() {
        // List.of é imutável: se o método tentasse alterá-la, o teste quebraria com exceção
        List<String> input = List.of("#EXTINF:4.000000,", "canal120.ts");

        List<String> result = rewriter.rewriteAll(input);

        assertThat(result).isNotSameAs(input);
        assertThat(input).containsExactly("#EXTINF:4.000000,", "canal120.ts");
    }
}