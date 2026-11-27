package br.com.minissai.stitcher.ads;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdServiceConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(AdServiceConfig.class);

    private MockWebServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.close(); // se não compilar, use server.shutdown() (versões antigas)
    }

    private String baseUrl() {
        return "http://localhost:" + server.getPort();
    }

    private ApplicationContextRunner comPropriedades(String url, int timeoutMs) {
        return runner.withPropertyValues(
                "stitcher.ad-service.url=" + url,
                "stitcher.ad-service.timeout-ms=" + timeoutMs);
    }

    @Test
    void beanAdServiceRestClientExisteQuandoAsPropriedadesEstaoDefinidas() {
        comPropriedades("http://localhost:8081", 200).run(ctx ->
                assertThat(ctx).hasBean("adServiceRestClient"));
    }

    @Test
    void restClientUsaAUrlBaseConfigurada() {
        server.enqueue(new MockResponse.Builder().body("ok").build());

        comPropriedades(baseUrl(), 500).run(ctx -> {
            RestClient client = ctx.getBean("adServiceRestClient", RestClient.class);

            String corpo = client.get().uri("/ads").retrieve().body(String.class);

            // só chega "ok" se a chamada relativa "/ads" foi para o servidor da baseUrl
            assertThat(corpo).isEqualTo("ok");
        });
    }

    @Test
    void respostaMaisLentaQueOTimeoutLancaExcecaoDeRestClient() {
        server.enqueue(new MockResponse.Builder()
                .body("ok")
                .headersDelay(1, TimeUnit.SECONDS)   // servidor demora 1 s
                .build());

        comPropriedades(baseUrl(), 200).run(ctx -> {   // cliente desiste em 200 ms
            RestClient client = ctx.getBean("adServiceRestClient", RestClient.class);

            assertThatThrownBy(() -> client.get().uri("/ads").retrieve().body(String.class))
                    .isInstanceOf(RestClientException.class);
        });
    }

    @Test
    void servidorForaDoArNaoQuebraEGeraExcecaoDeRestClient() throws IOException {
        int portaFechada;
        try (ServerSocket socket = new ServerSocket(0)) {
            portaFechada = socket.getLocalPort();
        } // fechou: ninguém escuta nessa porta

        comPropriedades("http://localhost:" + portaFechada, 200).run(ctx -> {
            RestClient client = ctx.getBean("adServiceRestClient", RestClient.class);

            assertThatThrownBy(() -> client.get().uri("/ads").retrieve().body(String.class))
                    .isInstanceOf(RestClientException.class);
        });
    }

    @Test
    void contextoNaoSobeSemAPropriedadeDeUrl() {
        runner.withPropertyValues("stitcher.ad-service.timeout-ms=200")
                .run(ctx -> assertThat(ctx).hasFailed());
    }
}