package br.com.minissai.stitcher.ads;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
    Fonte de anuncio para FALLBACK e testes
 */
@Component
public class FixedAdProvider implements AdProvider {

    private static final List<String> AD_IDS = List.of("ad1", "ad2");
    private static final int SEGMENTS_PER_AD = 4;
    private static final double SEGMENT_SECONDS = 4.0;

    private final String originUrl;

    public FixedAdProvider(@Value("${stitcher.origin-url}") String originUrl){
        // evita "//" na URL final se a configuração terminar com barra
        this.originUrl = originUrl.endsWith("/")
                ? originUrl.substring(0, originUrl.length() - 1)
                : originUrl;
    }

    // O canal ainda não é usado: o ADS real vai decidir por canal e sessão.
    public List<Ad> adsFor(AdBreakRequest request) {
        return AD_IDS.stream().map(this::buildAd).toList();
    }

    private Ad buildAd(String id) {
        List<AdSegment> segments = IntStream.range(0, SEGMENTS_PER_AD)
                .mapToObj(i -> new AdSegment(segmentUrl(id, i), SEGMENT_SECONDS))
                .toList();
        return new Ad(id, segments);
    }

    //TODO MUDEI AQUI, VAMOS REVISITAR
    private String segmentUrl(String adId, int index) {
        return "ads/" + adId + "/" + adId + "_" + index + ".ts";
    }
}