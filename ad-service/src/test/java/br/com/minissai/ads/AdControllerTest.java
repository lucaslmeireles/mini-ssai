package br.com.minissai.ads;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.service.AdService;
import br.com.minissai.ads.web.AdController;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AdController.class)
class AdControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AdService service;   // falso: aqui só testamos a camada web

    @Test
    void devolveOContratoQueOStitcherEspera() throws Exception {
        var campaign = new Campaign("C1", new Ad("A1", "Teste"),
                LocalDateTime.parse("2026-11-01T00:00"),
                LocalDateTime.parse("2026-11-30T00:00"),
                1500,
                List.of(new AdSegment("ads/ad1/ad1_0.ts", 4), new AdSegment("ads/ad1/ad1_1.ts", 4)),
                Set.of("canal1"));
        when(service.getAds(any())).thenReturn(List.of(campaign));

        mvc.perform(get("/ads").param("channel", "canal1")
                .param("maxDuration", "32")
                .param("viewerId", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDuration").value(8.0))
                .andExpect(jsonPath("$.ads[0].id").value("A1"))
                .andExpect(jsonPath("$.ads[0].campaignId").value("C1"))
                .andExpect(jsonPath("$.ads[0].segments[0].url").value("ads/ad1/ad1_0.ts"))
                .andExpect(jsonPath("$.ads[0].segments[0].duration").value(4.0));
    }

    @Test
    void semAnunciosDevolveListaVazia() throws Exception {
        when(service.getAds(any())).thenReturn(List.of());

        mvc.perform(get("/ads").param("channel", "canal1").param("maxDuration", "32").param("viewerId", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ads").isEmpty())
                .andExpect(jsonPath("$.totalDuration").value(0.0));
    }

    @Test
    void repassaCanalEDuracaoMaximaParaOService() throws Exception {
        when(service.getAds(any())).thenReturn(List.of());

        mvc.perform(get("/ads").param("channel", "canal1").param("maxDuration", "32").param("viewerId", UUID.randomUUID().toString()))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(AdRequest.class);
        verify(service).getAds(captor.capture());
        assertThat(captor.getValue().channel()).isEqualTo("canal1");
        assertThat(captor.getValue().maxDuration()).isEqualTo(Duration.ofSeconds(32));
    }

}