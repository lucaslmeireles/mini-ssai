package br.com.minissai.stitcher.ads;

import com.github.benmanes.caffeine.cache.Ticker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

public class SessionAdProviderTest {


    private final Ad fixo = new Ad("fixo", List.of(new AdSegment("ads/fixo.ts", 4)));
    private final AtomicInteger chamadas = new AtomicInteger();
    private final AdProvider delegado = request -> {
        chamadas.incrementAndGet();

        return List.of(fixo);
    };
    private final AtomicLong agora = new AtomicLong();
    private final Ticker ticker = agora::get;

    private SessionAdProvider provider;

    @BeforeEach
    void setUp() {
        provider = new SessionAdProvider(delegado, ticker, new SimpleMeterRegistry());
    }


    private static AdBreakRequest request(UUID viewerId, String channel, String breakId) {
        return new AdBreakRequest(channel, 32, viewerId, breakId);
    }

    @Test
    void mesmaChaveConsultaODelegadoUmaVez(){
        UUID viewerId = getUUID();
        provider.adsFor(new AdBreakRequest("canal", 32, viewerId, "654897"));
        provider.adsFor(new AdBreakRequest("canal", 32, viewerId, "654897"));
        assertThat(chamadas.get()).isEqualTo(1);
    }

    @Test
    void espectadoresDiferentesConsultamSeparadamente(){
        provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "654897"));
        provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "654897"));
        assertThat(chamadas.get()).isEqualTo(2);
    }

    @Test
    void entradaExpiradaConsultaODelegadoDeNovo() {
        AdBreakRequest request = request(getUUID(), "canal", "1354");

        provider.adsFor(request);
        assertThat(chamadas.get()).isEqualTo(1);

        agora.addAndGet(SessionAdProvider.TTL.toNanos() - 1);   // quase vencendo
        provider.adsFor(request);
        assertThat(chamadas.get()).isEqualTo(1);                // ainda reaproveita

        agora.addAndGet(Duration.ofMinutes(2).toNanos() + 1);                                     // passou da validade
        provider.adsFor(request);
        assertThat(chamadas.get()).isEqualTo(2);                // consultou de novo
    }

    @Test
    void canaisDiferentesConsultamSeparadamente() {
        UUID viewerId = getUUID();
        AdBreakRequest request1 = request(viewerId, "canal", "1354");
        AdBreakRequest request2 = request(viewerId, "canal2", "1354");

        provider.adsFor(request1);
        provider.adsFor(request2);
        assertThat(chamadas.get()).isEqualTo(2);
    }

    @Test
    void intervalosDiferentesConsultamSeparadamente() {
        UUID viewerId = getUUID();
        AdBreakRequest request1 = request(viewerId, "canal", "1354");
        AdBreakRequest request2 = request(viewerId, "canal2", "1356");

        provider.adsFor(request1);
        provider.adsFor(request2);
        assertThat(chamadas.get()).isEqualTo(2);

    }


    @Test
    void falhaDoDelegadoNaoFicaGuardadaNoCache() {
        AdProvider falhaNaPrimeira = request -> {
            if (chamadas.incrementAndGet() == 1) {
                throw new IllegalStateException("ad-service caiu");
            }
            return List.of(fixo);
        };
        SessionAdProvider provider = new SessionAdProvider(falhaNaPrimeira, ticker, new SimpleMeterRegistry());
        AdBreakRequest request = request(getUUID(), "canal", "12354");

        assertThatThrownBy(() -> provider.adsFor(request))
                .isInstanceOf(IllegalStateException.class);

        assertThat(provider.adsFor(request)).containsExactly(fixo);
        assertThat(chamadas.get()).isEqualTo(2);
    }

    @Test
    void variasThreadsNoMesmoIntervaloConsultamODelegadoUmaVez() throws Exception {
        int threads = 8;
        UUID viewerId = getUUID();
        AdProvider lento = request -> {
            chamadas.incrementAndGet();
            try {
                Thread.sleep(50);                               // abre a janela da corrida
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            return List.of(fixo);
        };
        SessionAdProvider provider = new SessionAdProvider(lento, ticker, new SimpleMeterRegistry());
        AdBreakRequest request = request(viewerId, "canal", "12365");

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch prontas = new CountDownLatch(threads);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<List<Ad>>> futuros = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futuros.add(executor.submit(() -> {
                    prontas.countDown();                        // "estou pronta"
                    largada.await();                            // espera o tiro de largada
                    return provider.adsFor(request);
                }));
            }

            assertThat(prontas.await(5, TimeUnit.SECONDS)).isTrue();
            largada.countDown();                                // todas partem juntas

            List<List<Ad>> resultados = new ArrayList<>();
            for (Future<List<Ad>> futuro : futuros) {
                resultados.add(futuro.get(5, TimeUnit.SECONDS));
            }

            assertThat(chamadas.get()).isEqualTo(1);
            assertThat(resultados).allSatisfy(r -> assertThat(r).containsExactly(fixo));
        } finally {
            executor.shutdownNow();
        }
    }

    @Nested
    class ComServidorSimulado {

        private final AtomicInteger chamadasDoFallback = new AtomicInteger();
        private final AdProvider fallback = request -> {
            chamadasDoFallback.incrementAndGet();
            return List.of(fixo);
        };

        @Test
        void decisaoDoFallbackTambemEhReaproveitada() {
            RestClient.Builder builder = RestClient.builder().baseUrl("http://ads.test");
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            server.expect(ExpectedCount.once(), anything()).andRespond(withServerError());

            SessionAdProvider provider =
                    new SessionAdProvider(new AdServiceAdProvider(builder.build(), fallback, new SimpleMeterRegistry()), new SimpleMeterRegistry());
            AdBreakRequest request = request(getUUID(), "canal", "32165");

            List<Ad> primeira = provider.adsFor(request);
            List<Ad> segunda = provider.adsFor(request);

            assertThat(primeira).containsExactly(fixo);
            assertThat(segunda).containsExactly(fixo);
            assertThat(chamadasDoFallback.get()).isEqualTo(1);
            server.verify();
        }
    }

    private static UUID getUUID() {
        return UUID.randomUUID();
    }
}
