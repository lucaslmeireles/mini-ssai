package br.com.minissai.stitcher;

import br.com.minissai.stitcher.manifest.ManifestService;
import br.com.minissai.stitcher.web.StitcherController;
import org.apache.coyote.BadRequestException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@WebMvcTest(StitcherController.class)
public class StitcherControllerTest {

    @MockitoBean
    private ManifestService manifestService;

    @Autowired
    private MockMvc mockMvc;

    private final AtomicReference<String> viewerIdRef = new AtomicReference<String>();
    @AfterEach
    void clear() {
        MDC.clear();
    }
    @Test
    void controllerColocaOViewerIdNoMdcDuranteAChamadaAoServico() throws  Exception{
        UUID viewerId = UUID.randomUUID();
        when(manifestService.stitchManifest("canal", viewerId)).thenAnswer(ans -> {
            viewerIdRef.set(MDC.get("viewerId"));
            return "EXT" ;

        });
        mockMvc.perform(get("/live/canal/manifest.m3u8").param("viewerId", viewerId.toString())).andExpect(status().isOk());
        assertThat(viewerIdRef.get()).isEqualTo(viewerId.toString());
    }

    @Test
    void mdcFicaLimpoDepoisDaRequisicao() throws Exception  {
        UUID viewerId = UUID.randomUUID();
        when(manifestService.stitchManifest("canal", viewerId)).thenReturn("EXT");
        mockMvc.perform(get("/live/canal/manifest.m3u8").param("viewerId", viewerId.toString())).andExpect(status().isOk());
        assertThat(MDC.get("viewerId")).isEqualTo(null);
    }

    @Test
    void mdcFicaLimpoMesmoQuandoOServicoLancaExcecao() throws  Exception{
        UUID viewerId = UUID.randomUUID();
        when(manifestService.stitchManifest("canal", viewerId)).thenThrow(new IllegalStateException("kaboom"));
        assertThatThrownBy(() ->
                mockMvc.perform(get("/live/canal/manifest.m3u8").param("viewerId", viewerId.toString())))
                .hasCauseInstanceOf(IllegalStateException.class);
        assertThat(MDC.get("viewerId")).isEqualTo(null);
    }

    @Test
    void semViewerIdDevolve400() throws  Exception{
        mockMvc.perform(get("/live/canal/manifest.m3u8")).andExpect(status().isBadRequest());
    }

    @Test
    void viewerIdForaDoFormatoUuidDevolve400() throws Exception {
        mockMvc.perform(get("/live/canal/manifest.m3u8").param("viewerId", "NÃOÉUMUUUID")).andExpect(status().isBadRequest());

    }
}
