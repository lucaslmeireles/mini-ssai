package br.com.minissai.ads.catalog;

import br.com.minissai.ads.catalog.exceptions.InvalidCatalogException;
import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;


public class JsonCampaignProviderTest {


    @Test
    void leCampanhasDeUmArquivoValido() {
        var provider = providerOf("catalog/campaign.json");
        assertThat(provider.adsFor()).hasSize(1);
    }

    @Test
    void entradaValidaViraCampanhaComOsMesmosDados() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource, 4.0);
        Campaign campaign = provider.adsFor().getFirst();

        assertThat(campaign.id()).isEqualTo("camp1");
        assertThat(campaign.ad()).isEqualTo(new Ad("ad1", "Empresa Exemplo"));
        assertThat(campaign.startDate()).isEqualTo(LocalDateTime.of(2026, 11, 1, 0, 0));
        assertThat(campaign.endDate()).isEqualTo(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
        assertThat(campaign.budget()).isEqualTo(1000);
        assertThat(campaign.segments()).containsExactly(
                new AdSegment("http://localhost:8000/ads/ad1/ad1_0.ts", 4.0),
                new AdSegment("http://localhost:8000/ads/ad1/ad1_1.ts", 4.0));
    }


    @Test
    void duracaoDaCampanhaVemDaSomaDosSegmentosDoArquivo() {
        var provider = providerOf("catalog/campaign.json");
        List<Campaign> campaigns = provider.adsFor();
        assertThat(campaigns.getFirst().duration()).isEqualTo(Duration.ofMillis(Math.round(8.0 * 1000)));
    }

    @Test
    void arquivoSemCampanhasRetornaListaVazia() {
        var provider = providerOf("catalog/campaign_without_content.json");
        assertThat(provider.adsFor()).isEmpty();
    }

    @Test
    void arquivoInexistenteFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/file_not_exists.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Catalog not found: class path resource [catalog/file_not_exists.json]");
    }

    @Test
    void jsonInvalidoFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/invalid_format.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Can not read catalog: class path resource [catalog/invalid_format.json]");
    }

    @Test
    void campanhaSemSegmentosFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_without_segments.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("empty segments");
    }

    @Test
    void periodoComInicioDepoisDoFimFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_invalid_date.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("date invalid");
    }

    @Test
    void listaDevolvidaNaoPodeSerModificadaPorQuemChama() {
        var provider = providerOf("catalog/campaign.json");
        List<Campaign> campaigns = provider.adsFor();
        assertThatThrownBy(() -> campaigns.add(campaigns.getFirst())).isInstanceOf(UnsupportedOperationException.class);

    }

    @Test
    void idsDeCampanhaRepetidosFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_duplicate.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Duplicated campaign id: camp1");

    }

    @Test
    void umaCampanhaInvalidaNoMeioDoArquivoImpedeASubida() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_with_invalid_in_the_middle.json"), 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("empty segments");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        sem id          | {"ad":{"id":"a","company":"x"},"startDate":"2026-11-01T00:00:00","endDate":"2026-12-01T00:00:00","budget":1,"segments":[{"url":"u","duration":4.0}]}
        sem anunciante  | {"id":"c1","startDate":"2026-11-01T00:00:00","endDate":"2026-12-01T00:00:00","budget":1,"segments":[{"url":"u","duration":4.0}]}
        """)
    void campanhaInvalidaFazAInicializacaoFalhar(String caso, String campanhaJson) {
        Resource resource = new ByteArrayResource(("[" + campanhaJson + "]").getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class);
    }

    @Test
    void campoDeCanaisAusenteNoJsonSignificaTodosOsCanais() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": null,
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource, 4.0);
        Campaign campaign = provider.adsFor().getFirst();

        assertThat(campaign.allowedChannels()).isEmpty();

    }

    @Test
    void leOsCanaisPermitidosDaCampanha() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource,4.0);
        Campaign campaign = provider.adsFor().getFirst();

        assertThat(campaign.allowedChannels()).containsAll(Set.of("canal1", "canal2"));
    }

    @Test
    void anuncioComSegmentosDoTamanhoDoTargetEUltimoMenorEAceito() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 3.5 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource,4.0);
        Campaign campaign = provider.adsFor().getFirst();
        assertThat(campaign.segments().get(0).duration()).isEqualTo(4.0);
        assertThat(campaign.segments().get(1).duration()).isEqualTo(4.0);
        assertThat(campaign.segments().get(2).duration()).isEqualTo(3.5);
    }

    @Test
    void segmentoDoMeioComDuracaoDiferenteDoTargetFazAInicializacaoFalhar() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 7.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 3.5 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class);

    }


    @Test
    void ultimoSegmentoMaiorQueOTargetMaisATolerânciaFazAInicializacaoFalhar() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 5.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("campaign camp1: segment 2 has 5.00s, expected between 3.50s and 4.50s (only the last may be shorter)");
    }

    @Test
    void segmentoDoMeioNoLimiteInferiorDaToleranciaEAceito() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 3.5 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 3.5 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource,4.0);
        Campaign campaign = provider.adsFor().getFirst();
        assertThat(campaign.segments().get(0).duration()).isEqualTo(4.0);
        assertThat(campaign.segments().get(1).duration()).isEqualTo(3.5);
        assertThat(campaign.segments().get(2).duration()).isEqualTo(3.5);
    }      // 3.5 com target 4

    @Test
    void segmentoDoMeioAbaixoDoLimiteInferiorFalha() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 3.49 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 4.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("campaign camp1: segment 1 has 3.49s, expected between 3.50s and 4.50s (only the last may be shorter)");
    }

    @Test
    void segmentoNoLimiteSuperiorExatoFalha() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.51 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 5.0 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("campaign camp1: segment 0 has 4.51s, expected between 3.50s and 4.50s (only the last may be shorter)");
    }

    @Test
    void segmentoLogoAbaixoDoLimiteSuperiorEAceito() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.49 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 3.5 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 3.5 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource,4.0);
        Campaign campaign = provider.adsFor().getFirst();
        assertThat(campaign.segments().get(0).duration()).isEqualTo(4.49);
        assertThat(campaign.segments().get(1).duration()).isEqualTo(3.5);
        assertThat(campaign.segments().get(2).duration()).isEqualTo(3.5);
    }

    @Test
    void anuncioComUmSoSegmentoMaisCurtoQueOTargetEAceito() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_2.ts", "duration": 3.5 }
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        JsonCampaignProvider provider = new JsonCampaignProvider(resource,4.0);
        Campaign campaign = provider.adsFor().getFirst();
        assertThat(campaign.segments().get(0).duration()).isEqualTo(4.0);
        assertThat(campaign.segments().get(1).duration()).isEqualTo(4.0);
        assertThat(campaign.segments().get(2).duration()).isEqualTo(3.5);
    }


    @Test
    void campoDesconhecidoNoJsonFazAInicializacaoFalhar() {
        String json = """
            [
              { "id": "camp1",
                "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                "allowedChanels": ["canal1"],
                "startDate": "2026-11-01T00:00:00",
                "endDate": "2026-12-31T23:59:59",
                "budget": 1000,
                "segments": [ { "url": "u", "duration": 4.0 } ] }
            ]
            """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Can not read catalog");
    }

    @Test
    void segmentoNuloFalhaNaIncializacao() {
        String json = """
                    [
                      {
                        "id": "camp1",
                        "ad": { "id": "ad1", "company": "Empresa Exemplo" },
                        "allowedChannels": ["canal1", "canal2"],
                        "startDate": "2026-11-01T00:00:00",
                        "endDate": "2026-12-31T23:59:59",
                        "budget": 1000,
                        "segments": [
                          { "url": "http://localhost:8000/ads/ad1/ad1_0.ts", "duration": 4.0 },
                          { "url": "http://localhost:8000/ads/ad1/ad1_1.ts", "duration": 4.0 },
                          null
                        ]
                      }
                    ]
                """;
        Resource resource = new ByteArrayResource(json.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JsonCampaignProvider(resource, 4.0))
                .isInstanceOf(InvalidCatalogException.class);

    }



    private JsonCampaignProvider providerOf(String resourceName) {
        return new JsonCampaignProvider(new ClassPathResource(resourceName), 4.0);
    }
}
