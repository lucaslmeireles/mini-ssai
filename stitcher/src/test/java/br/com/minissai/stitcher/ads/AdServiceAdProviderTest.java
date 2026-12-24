package br.com.minissai.stitcher.ads;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AdServiceAdProviderTest {

    private static final String JSON = """
            {"totalDuration":16.0,"ads":[
              {"id":"ad1","campaignId":"C1","segments":[
                {"url":"ads/ad1/ad1_0.ts","duration":4.0},
                {"url":"ads/ad1/ad1_1.ts","duration":4.0}]}]}
            """;

    private final Ad fixo = new Ad("fixo", List.of(new AdSegment("ads/fixo.ts", 4)));
    private final AtomicReference<Double> duracaoRecebidaPeloFallback = new AtomicReference<>();
    private final AdProvider fallback = (request) -> {
        duracaoRecebidaPeloFallback.set(request.breakSeconds());
        return List.of(fixo);
    };

    private MockRestServiceServer server;
    private AdServiceAdProvider provider;
    private  SimpleMeterRegistry registry = new SimpleMeterRegistry();
    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ads.test");
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new AdServiceAdProvider(builder.build(), fallback,registry);
    }

    @Test
    void devolveOsAnunciosDoAdService() {
        UUID viewerId = getUUID();
        server.expect(requestTo("http://ads.test/ads?channel=canal&maxDuration=32.0&viewerId=" + viewerId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON, MediaType.APPLICATION_JSON));

        List<Ad> ads = provider.adsFor(new AdBreakRequest("canal", 32, viewerId, "break"));

        assertThat(ads).hasSize(1);
        assertThat(ads.get(0).id()).isEqualTo("ad1");
        assertThat(ads.get(0).segments().get(0).url()).isEqualTo("ads/ad1/ad1_0.ts");
        assertThat(ads.get(0).segments().get(0).duration()).isEqualTo(4.0);
    }

    @ParameterizedTest
    @CsvSource({
            "32,    32.0",
            "30.1,  30.1",
            "240,   240.0"
    })
    void enviaADuracaoDoIntervaloNaUrl(double breakSeconds, String esperadoNaUrl) {
        UUID viewerId = getUUID();
        server.expect(requestTo("http://ads.test/ads?channel=canal&maxDuration=" + esperadoNaUrl + "&viewerId=" + viewerId))
                .andRespond(withSuccess(JSON, MediaType.APPLICATION_JSON));

        provider.adsFor(new AdBreakRequest("canal", breakSeconds, viewerId, "break"));

        server.verify();
    }

    @Test
    void usaFallbackQuandoOAdServiceDaErro() {
        server.expect(requestTo(containsString("/ads"))).andRespond(withServerError());

        assertThat(provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "break"))).containsExactly(fixo);
    }

    @Test
    void usaFallbackQuandoNaoHaConexaoOuHaTimeout() {
        server.expect(requestTo(containsString("/ads")))
                .andRespond(withException(new IOException("timeout")));

        assertThat(provider.adsFor(new AdBreakRequest("canal", 32, getUUID() , "break"))).containsExactly(fixo);
    }

    @Test
    void usaFallbackQuandoARespostaVemSemAnuncios() {
        server.expect(requestTo(containsString("/ads")))
                .andRespond(withSuccess("{\"totalDuration\":0.0,\"ads\":[]}", MediaType.APPLICATION_JSON));

        assertThat(provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "break"))).containsExactly(fixo);
    }

    @Test
    void repassaADuracaoDoIntervaloParaOFallback() {
        server.expect(requestTo(containsString("/ads"))).andRespond(withServerError());

        provider.adsFor(new AdBreakRequest("canal", 240, getUUID(), "break"));

        assertThat(duracaoRecebidaPeloFallback.get()).isEqualTo(240.0);
    }

    @Test
    void chamadaBemSucedidaRegistraTimerSuccessENaoIncrementaFallback(){
        UUID viewerId = getUUID();
        server.expect(requestTo("http://ads.test/ads?channel=canal&maxDuration=32.0&viewerId=" + viewerId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(JSON, MediaType.APPLICATION_JSON));
        provider.adsFor(new AdBreakRequest("canal", 32, viewerId, "break"));
        assertThat(registry.get("ad.service.call").tag("outcome", "success").timer().count()).isEqualTo(1);
        assertThat(registry.find("ad.service.fallback").tag("reason", "error").counter().count()).isEqualTo(0);
    }

    @Test
    void erroDoAdServiceIncrementaFallbackComReasonErrorERegistraTimerComOutcomeError() {
        server.expect(anything()).andRespond(withServerError());
        provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "break"));
        assertThat(registry.get("ad.service.call").tag("outcome", "error").timer().count()).isEqualTo(1);
        assertThat(registry.get("ad.service.fallback").tag("reason", "error").counter().count()).isEqualTo(1);
    }

    @Test
    void timeoutDoAdServiceIncrementaFallbackComReasonTimeout() {
        server.expect(anything()).andRespond(request -> {
            throw new IOException("HTTP request timed out",
                    new HttpTimeoutException("request timed out"));
        });

        provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "break"));

        assertThat(registry.get("ad.service.fallback").tag("reason", "timeout").counter().count())
                .isEqualTo(1.0);
    }


    @Test
    void respostaSemAnunciosIncrementaFallbackComReasonEmptyERegistraTimerComOutcomeEmpty() {
        UUID viewerId = getUUID();
        server.expect(requestTo("http://ads.test/ads?channel=canal&maxDuration=32.0&viewerId=" + viewerId)).andRespond(withSuccess("{\"ads\":[]}", MediaType.APPLICATION_JSON));
        provider.adsFor(new AdBreakRequest("canal", 32, viewerId, "break"));
        assertThat(registry.get("ad.service.call").tag("outcome", "empty").timer().count()).isEqualTo(1);
        assertThat(registry.get("ad.service.fallback").tag("reason", "empty").counter().count()).isEqualTo(1);
    }

    @Test
    void excecaoInesperadaAindaRegistraOTimerComOutcomeError() {
        server.expect(anything()).andRespond(request -> {
            throw new IllegalStateException("KABOOM");
        });

        assertThatThrownBy(() -> provider.adsFor(new AdBreakRequest("canal", 32, getUUID(), "break")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(registry.get("ad.service.call").tag("outcome", "error").timer().count())
                .isEqualTo(1);

        assertThat(duracaoRecebidaPeloFallback.get()).isNull();
    }

    private UUID getUUID() {
        return UUID.randomUUID();
    }
}