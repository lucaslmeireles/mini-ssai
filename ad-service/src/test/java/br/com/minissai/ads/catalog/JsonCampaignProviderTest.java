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
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;


public class JsonCampaignProviderTest {

    private final ObjectMapper mapper = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @Test
    void leCampanhasDeUmArquivoValido() {
        var provider = new JsonCampaignProvider(new ClassPathResource("catalog/campaign.json"), mapper);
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
        JsonCampaignProvider provider = new JsonCampaignProvider(resource, mapper);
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
        var provider = new JsonCampaignProvider(new ClassPathResource("catalog/campaign.json"), mapper);
        List<Campaign> campaigns = provider.adsFor();
        assertThat(campaigns.getFirst().duration()).isEqualTo(Duration.ofMillis(Math.round(8.0 * 1000)));
    }

    @Test
    void arquivoSemCampanhasRetornaListaVazia() {
        var provider = new JsonCampaignProvider(new ClassPathResource("catalog/campaign_without_content.json"), mapper);
        assertThat(provider.adsFor()).isEmpty();
    }

    @Test
    void arquivoInexistenteFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/file_not_exists.json"), mapper))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Catalog not found: class path resource [catalog/file_not_exists.json]");
    }

    @Test
    void jsonInvalidoFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/invalid_format.json"), mapper))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Can not read catalog: class path resource [catalog/invalid_format.json]");
    }

    @Test
    void campanhaSemSegmentosFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_without_segments.json"), mapper))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("empty segments");
    }

    @Test
    void periodoComInicioDepoisDoFimFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_invalid_date.json"), mapper))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("date invalid");
    }

    @Test
    void listaDevolvidaNaoPodeSerModificadaPorQuemChama() {
        var provider = new JsonCampaignProvider(new ClassPathResource("catalog/campaign.json"), mapper);
        List<Campaign> campaigns = provider.adsFor();
        assertThatThrownBy(() -> campaigns.add(campaigns.getFirst())).isInstanceOf(UnsupportedOperationException.class);

    }

    @Test
    void idsDeCampanhaRepetidosFazAInicializacaoFalhar() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_duplicate.json"), mapper))
                .isInstanceOf(InvalidCatalogException.class)
                .hasMessageContaining("Duplicated campaign id: camp1");

    }

    @Test
    void umaCampanhaInvalidaNoMeioDoArquivoImpedeASubida() {
        assertThatThrownBy(() -> new JsonCampaignProvider(new ClassPathResource("catalog/campaign_with_invalid_in_the_middle.json"), mapper))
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

        assertThatThrownBy(() -> new JsonCampaignProvider(resource, mapper))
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
        JsonCampaignProvider provider = new JsonCampaignProvider(resource, mapper);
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
        JsonCampaignProvider provider = new JsonCampaignProvider(resource, mapper);
        Campaign campaign = provider.adsFor().getFirst();

        assertThat(campaign.allowedChannels()).containsAll(Set.of("canal1", "canal2"));
    }
}
