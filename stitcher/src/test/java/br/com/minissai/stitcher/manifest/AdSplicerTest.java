package br.com.minissai.stitcher.manifest;


import br.com.minissai.stitcher.ads.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;


class AdSplicerTest {

    private static final double SEGMENT_SECONDS = 4.0;
    private static final int SEGMENTS_PER_AD = 4; // 4 x 4 s = 16 s por anúncio
    private final UUID viewerId = UUID.randomUUID();
    private final AdSplicer splicer = new AdSplicer(new TimelineService(), new DiscontinuityTracker(new SimpleMeterRegistry()));
    private final AdProvider provider = new FixedAdProvider("http://localhost:8000/");
    private final List<AdBreakRequest> requests = new ArrayList<>();
    private final AdProvider gravador = request -> {
        requests.add(request);
        return createAds(2);
    };
    @Test
    @DisplayName("intervalo inteiro na janela: troca os 8 segmentos por dois anúncios, com DISCONTINUITY nas emendas")
    void insereAnunciosNaJanela() throws IOException {
        List<String> input = readResource("splice-completo-entrada.m3u8");
        List<String> expected = readResource("splice-completo-esperado.m3u8");

        List<String> result = splicer.splice(input, provider, "canal", viewerId);

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("janela começa no meio do intervalo: continua o anúncio de onde parou (20s = segmento 5)")
    void continuaComOsAnunciosNoMeioDaJanela() throws IOException {
        List<String> input = readResource("splice-meio-entrada.m3u8");
        List<String> expected = readResource("splice-meio-esperado.m3u8");

        List<String> result = splicer.splice(input, provider, "canal", viewerId);

        assertThat(result).containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("sem intervalo na janela: o manifesto volta igual")
    void deixaManifestoSemModificacoesSemAnuncio() {
        List<String> input = List.of(
                "#EXTM3U",
                "#EXT-X-VERSION:3",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:140",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXTINF:4.000000,",
                "canal140.ts",
                "#EXTINF:4.000000,",
                "canal141.ts");

        List<String> result = splicer.splice(input, provider, "canal", viewerId);

        assertThat(result).containsExactlyElementsOf(input);
    }

    @ParameterizedTest
    @CsvSource({
            "'#EXT-X-CUE-OUT:DURATION=35', 35.0",
            "'#EXT-X-CUE-OUT:DURATION=35.67', 35.67",
            "'#EXT-X-CUE-OUT:DURATION=30.1', 30.1",
            "'#EXT-X-CUE-OUT-CONT:35.67/45', 45.0",
            "'#EXT-X-CUE-OUT-CONT:8.0/30.1', 30.1",
            "'#EXT-X-CUE-OUT-CONT:8/32', 32.0"
    })
    void cueComNumerosInteirosOuDecimaisPassaOTotalDoIntervaloAoProvider(String linhaCue, double esperado) {
        List<Double> duracoesPedidas = new ArrayList<>();
        AdProvider provider = (request) -> {
            duracoesPedidas.add(request.breakSeconds());
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                linhaCue,
                "#EXTINF:4.000000,",
                "seg100.ts");

        splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(List.of(esperado), duracoesPedidas);
    }
    @Test
    void providerVazioComVariasLinhasContEChamadoUmaSoVez() {
        AtomicInteger chamadas = new AtomicInteger();
        AdProvider provider = (request) -> {
            chamadas.incrementAndGet();
            return List.of();
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXT-X-CUE-OUT-CONT:8.0/32.0",
                "#EXTINF:4.000000,",
                "seg102.ts",
                "#EXT-X-CUE-OUT-CONT:12.0/32.0",
                "#EXTINF:4.000000,",
                "seg103.ts",
                "#EXT-X-CUE-OUT-CONT:16.0/32.0",
                "#EXTINF:4.000000,",
                "seg104.ts");

        List<String> result = splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(1, chamadas.get());

        List<String> esperado = manifest.stream()
                .filter(l -> !l.startsWith("#EXT-X-CUE"))
                .toList();
        assertEquals(esperado, result);
        assertFalse(result.contains("#EXT-X-DISCONTINUITY"));
    }

    @Test
    void janelaComecandoNoMeioDoIntervaloDevolveAnuncios() {
        List<Double> duracoesPedidas = new ArrayList<>();
        AdProvider provider = (request) -> {
            duracoesPedidas.add(request.breakSeconds());
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-CUE-OUT-CONT:8.0/32.0",
                "#EXTINF:4.000000,",
                "seg102.ts",
                "#EXT-X-CUE-OUT-CONT:12.0/32.0",
                "#EXTINF:4.000000,",
                "seg103.ts");

        List<String> result = splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(List.of(32.0), duracoesPedidas);
        assertEquals(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_2.ts",
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_3.ts"), result);
    }

    @Test
    void cueOutSeguidoDeContChamaProviderUmaSoVez() {
        AtomicInteger chamadas = new AtomicInteger();
        AdProvider provider = (request) -> {
            chamadas.incrementAndGet();
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-CUE-OUT:DURATION=32",
                "#EXTINF:4.000000,",
                "seg100.ts",
                "#EXT-X-CUE-OUT-CONT:4.0/32.0",
                "#EXTINF:4.000000,",
                "seg101.ts");

        List<String> result = splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(1, chamadas.get());
        assertEquals(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_0.ts",
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_1.ts"), result);
    }

    @Test
    void anunciosMenoresQueOIntervaloGeramUmaSoDiscontinuityNaVolta() {
        AdProvider provider = (request) -> createAds(2);

        List<String> manifest = new ArrayList<>(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100"));
        for (int i = 0; i < 10; i++) {
            if (i == 0) {
                manifest.add("#EXT-X-CUE-OUT:DURATION=40");
            } else {
                manifest.add("#EXT-X-CUE-OUT-CONT:" + (i * 4.0) + "/40.0");
            }
            manifest.add("#EXTINF:4.000000,");
            manifest.add("seg" + (100 + i) + ".ts");
        }
        manifest.add("#EXT-X-CUE-IN");
        manifest.add("#EXTINF:4.000000,");
        manifest.add("seg110.ts");

        List<String> result = splicer.splice(manifest, provider, "canal1", viewerId);

        // Segmentos originais voltam a partir do seg108 (índice 8 >= 8 segmentos de anúncio)
        int volta = result.indexOf("seg108.ts");
        assertEquals("#EXT-X-DISCONTINUITY", result.get(volta - 2));

        // Nenhuma DISCONTINUITY depois da volta (seg109 e seg110 não ganham marca)
        assertFalse(result.subList(volta, result.size()).contains("#EXT-X-DISCONTINUITY"));

        // 3 no total: início do ad1, início do ad2 e a volta ao programa
        long marcas = result.stream().filter("#EXT-X-DISCONTINUITY"::equals).count();
        assertEquals(3, marcas);
    }

    @Test
    void anunciosDoTamanhoDoIntervaloVoltamAoProgramaPeloCueIn() {
        AdProvider provider = (request) -> createAds(2);

        List<String> result = splicer.splice(manifestComIntervalo(32, true), provider, "canal1", viewerId);

        // Nenhum segmento original do intervalo sobrevive
        assertFalse(result.contains("seg100.ts"));
        assertFalse(result.contains("seg107.ts"));

        // O programa volta em seg108, com a DISCONTINUITY logo antes do EXTINF
        int volta = result.indexOf("seg108.ts");
        assertEquals("#EXT-X-DISCONTINUITY", result.get(volta - 2));

        // 3 marcas: início do ad1, início do ad2 e a volta
        long marcas = result.stream().filter("#EXT-X-DISCONTINUITY"::equals).count();
        assertEquals(3, marcas);
    }

    @Test
    void cueOutComDuracaoDecimalPassaADuracaoExataAoProvider() {
        List<Double> duracoesPedidas = new ArrayList<>();
        AdProvider provider = (request) -> {
            duracoesPedidas.add(request.breakSeconds());
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-CUE-OUT:DURATION=30.1",
                "#EXTINF:4.000000,",
                "seg100.ts");

        splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(List.of(30.1), duracoesPedidas);
    }

    @ParameterizedTest
    @CsvSource({
            "'#EXT-X-CUE-OUT-CONT:8.0/30.1', 30.1",
            "'#EXT-X-CUE-OUT-CONT:8/32', 32.0"
    })
    void janelaSoComContPassaOTotalDoIntervaloAoProvider(String linhaCont, double esperado) {
        List<Double> duracoesPedidas = new ArrayList<>();
        AdProvider provider = (request) -> {
            duracoesPedidas.add(request.breakSeconds());
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                linhaCont,
                "#EXTINF:4.000000,",
                "seg102.ts");

        splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(List.of(esperado), duracoesPedidas);
    }

    @Test
    void semCueOProviderNaoEChamadoEOManifestoSaiIgual() {
        AtomicInteger chamadas = new AtomicInteger();
        AdProvider provider = (request) -> {
            chamadas.incrementAndGet();
            return createAds(2);
        };

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXTINF:4.000000,",
                "seg100.ts",
                "#EXTINF:4.000000,",
                "seg101.ts");

        List<String> result = splicer.splice(manifest, provider, "canal1", viewerId);

        assertEquals(0, chamadas.get());
        assertEquals(manifest, result);
    }
    @ParameterizedTest
    @CsvSource(
            {
                    "'#EXT-X-CUE-OUT:DURATION=32', 100, 2",
                    "'#EXT-X-CUE-OUT:DURATION=32', 101, 1"
            }
    )
    void breakIdEhONumeroAbsolutoDoSegmentoDoCueOut(String linhaCue, int mediaSequence, int segmentosAntes) {
        List<String> manifest = manifestoComCue(mediaSequence, segmentosAntes, linhaCue);

        splicer.splice(manifest, gravador, "canal1", viewerId);
        assertThat(requests.get(0).breakId()).isEqualTo("102");
    }

    @ParameterizedTest
    @CsvSource(
            {
                    "'#EXT-X-CUE-OUT-CONT:4.0/32.0', 103, 0",
                    "'#EXT-X-CUE-OUT-CONT:16.0/32.0', 106, 0"
            }
    )
    void breakIdEhOMesmoQuandoAJanelaComecaNoMeioDoIntervalo(String linhaCue, int mediaSequence, int segmentosAntes) {
        List<String> manifest = manifestoComCue(mediaSequence, segmentosAntes, linhaCue);

        splicer.splice(manifest, gravador, "canal1", viewerId);
        assertThat(requests.get(0).breakId()).isEqualTo("102");
    }

    @Test
    void breakIdMudaEntreDoisIntervalosDoMesmoManifesto() {

        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-CUE-OUT:DURATION=8",
                "#EXTINF:4.000000,",
                "seg100.ts",
                "#EXT-X-CUE-OUT-CONT:4.0/8.0",
                "#EXTINF:4.000000,",
                "seg101.ts",
                "#EXT-X-CUE-IN",
                "#EXTINF:4.000000,",
                "seg102.ts",
                "#EXT-X-CUE-OUT:DURATION=8",
                "#EXTINF:4.000000,",
                "seg103.ts",
                "#EXT-X-CUE-OUT-CONT:4.0/8.0",
                "#EXTINF:4.000000,",
                "seg104.ts");

        splicer.splice(manifest, gravador, "canal1", viewerId);
        assertThat(requests.get(0).breakId()).isEqualTo("100");
        assertThat(requests.get(1).breakId()).isEqualTo("103");


    }

    @Test
    void semMediaSequenceUsaZeroComoBase() {
        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-CUE-OUT:DURATION=8",
                "#EXTINF:4.000000,",
                "seg100.ts",
                "#EXT-X-CUE-OUT-CONT:4.0/8.0",
                "#EXTINF:4.000000,",
                "seg101.ts"
                );

        splicer.splice(manifest, gravador, "canal1", viewerId);
        assertThat(requests.get(0).breakId()).isEqualTo("0");
    }

    @Test
    void breakIdArredondaOTempoDecorridoEmVezDeTruncar() {
        List<String> manifest = List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100",
                "#EXT-X-CUE-OUT:DURATION=8",
                "#EXTINF:3.500000,",
                "seg100.ts",
                "#EXT-X-CUE-OUT-CONT:3.5/8.0",
                "#EXTINF:3.500000,",
                "seg101.ts"
        );
        splicer.splice(manifest, gravador, "canal1", viewerId);
        assertThat(requests.get(0).breakId()).isEqualTo("100");
    }


    @Test
    void discontinuityDaVoltaPermaneceAteOSegmentoSairDaJanela() {
        // 1: o último segmento do anúncio ainda está na janela
        List<String> primeira = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:101",
                "#EXT-X-CUE-OUT-CONT:4.0/8.0",
                "#EXTINF:4.000000,",
                "seg101.ts",
                "#EXT-X-CUE-IN",
                "#EXTINF:4.000000,",
                "seg102.ts"), gravador, "canal1", viewerId);

        assertThat(primeira).containsSubsequence(
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXT-X-DISCONTINUITY",
                "seg102.ts");

        // 2: o anúncio saiu, mas a marca do seg102 continua
        List<String> segunda = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:102",
                "#EXTINF:4.000000,",
                "seg102.ts",
                "#EXTINF:4.000000,",
                "seg103.ts"), gravador, "canal1", viewerId);

        assertThat(segunda).containsExactly(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:102",
                "#EXT-X-DISCONTINUITY-SEQUENCE:0",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "seg102.ts",
                "#EXTINF:4.000000,",
                "seg103.ts");

        // 3: o seg102 saiu, então a marca some e a sequência sobe
        List<String> terceira = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:103",
                "#EXTINF:4.000000,",
                "seg103.ts"), gravador, "canal1", viewerId);

        assertThat(terceira).containsExactly(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:103",
                "#EXT-X-DISCONTINUITY-SEQUENCE:1",
                "#EXTINF:4.000000,",
                "seg103.ts");
    }

    @Test
    void origemComDiscontinuitySequenceSomaComAsNossas() {
        // 1: fim do anúncio e volta ao programa na mesma janela
        List<String> primeira = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:101",
                "#EXT-X-DISCONTINUITY-SEQUENCE:5",
                "#EXT-X-CUE-OUT-CONT:4.0/8.0",
                "#EXTINF:4.000000,",
                "seg101.ts",
                "#EXT-X-CUE-IN",
                "#EXTINF:4.000000,",
                "seg102.ts"), gravador, "canal1", viewerId);

        assertThat(primeira).containsExactly(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:101",
                "#EXT-X-DISCONTINUITY-SEQUENCE:5",
                "#EXTINF:4.000000,",
                "http://localhost:8000/ads/ad1/ad1_1.ts",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "seg102.ts");

        // 2: o anúncio saiu, a marca do seg102 continua
        List<String> segunda = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:102",
                "#EXT-X-DISCONTINUITY-SEQUENCE:5",
                "#EXTINF:4.000000,",
                "seg102.ts"), gravador, "canal1", viewerId);

        assertThat(segunda).containsExactly(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:102",
                "#EXT-X-DISCONTINUITY-SEQUENCE:5",
                "#EXT-X-DISCONTINUITY",
                "#EXTINF:4.000000,",
                "seg102.ts");

        // 3: o seg102 saiu: 5 da origem + 1 nossa
        List<String> terceira = splicer.splice(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:103",
                "#EXT-X-DISCONTINUITY-SEQUENCE:5",
                "#EXTINF:4.000000,",
                "seg103.ts"), gravador, "canal1", viewerId);

        assertThat(terceira).containsExactly(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:103",
                "#EXT-X-DISCONTINUITY-SEQUENCE:6",
                "#EXTINF:4.000000,",
                "seg103.ts");
    }


    private List<Ad> createAds(int qtd_ads) {
        List<Ad> ads = new ArrayList<>();
        for (int i = 1; i <= qtd_ads;i++) {
            ads.add(ad(String.valueOf(i)));
        }
        return ads;
    }

    private Ad ad(String id) {
        List<AdSegment> segments = IntStream.range(0, SEGMENTS_PER_AD)
                .mapToObj(i -> new AdSegment(
                        "http://localhost:8000/ads/ad" + id + "/ad" + id + "_" + i + ".ts",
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

    private List<String> manifestComIntervalo(int duracao, boolean comCueIn) {
        int segmentosNoIntervalo = duracao / 4;
        List<String> manifest = new ArrayList<>(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                "#EXT-X-MEDIA-SEQUENCE:100"));
        for (int i = 0; i < segmentosNoIntervalo; i++) {
            if (i == 0) {
                manifest.add("#EXT-X-CUE-OUT:DURATION=" + duracao);
            } else {
                manifest.add(String.format(Locale.ROOT, "#EXT-X-CUE-OUT-CONT:%.1f/%.1f", i * 4.0, (double) duracao));
            }
            manifest.add("#EXTINF:4.000000,");
            manifest.add("seg" + (100 + i) + ".ts");
        }
        if (comCueIn) {
            manifest.add("#EXT-X-CUE-IN");
        }
        manifest.add("#EXTINF:4.000000,");
        manifest.add("seg" + (100 + segmentosNoIntervalo) + ".ts");
        return manifest;
    }

    private List<String> manifestoComCue(int mediaSequence, int segmentosAntes, String linhaCue) {
        List<String> manifest = new ArrayList<>(List.of(
                "#EXTM3U",
                "#EXT-X-TARGETDURATION:4",
                String.format("#EXT-X-MEDIA-SEQUENCE:%d", mediaSequence)));
        for (int i = 0; i < segmentosAntes; i++) {
            manifest.add("#EXTINF:4.000000,");
            manifest.add("seg" + (mediaSequence + i) + ".ts");
        }
        manifest.add(linhaCue);
        manifest.add("#EXTINF:4.000000,");
        manifest.add("seg" + (mediaSequence + segmentosAntes) + ".ts");

        return manifest;
    }



}