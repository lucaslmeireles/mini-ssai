package br.com.minissai.stitcher.ads;


import br.com.minissai.stitcher.web.AdResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;


@Component
public class AdServiceAdProvider implements AdProvider{

    private static final Logger log = LoggerFactory.getLogger(AdServiceAdProvider.class);

    private final RestClient client;
    private final AdProvider fallback;

    public AdServiceAdProvider(@Qualifier("adServiceRestClient") RestClient client, @Qualifier("fixedAdProvider") AdProvider fallback) {
        this.client = client;
        this.fallback = fallback;
    }

    public List<Ad> adsFor(AdBreakRequest request) {
        try {
            AdResponse response = client.get()
                    .uri("/ads?channel={c}&maxDuration={d}",request.channel(),request.breakSeconds())
                    .retrieve()
                    .body(AdResponse.class);

            if (response == null || response.ads() == null || response.ads().isEmpty()) {
                log.warn("AdService indisponível para o canal {}, usando fallback: {}", request.channel(), "serviço não retornou");
                return  fallback.adsFor(request);
            }
            log.info("AdService devolveu {} anúncio(s) para o canal {} breakKey: {}", response.ads().size(), request.channel(), new BreakKey(request.channel(), request.viewerId() , request.breakId()));
            return response.ads();
        } catch (RestClientException e) {
            log.warn("AdService indisponível para o canal {}, usando fallback: {}", request.channel(), e.getMessage());
            return fallback.adsFor(request);
        }
    }

}
