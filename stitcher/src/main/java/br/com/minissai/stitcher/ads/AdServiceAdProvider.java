package br.com.minissai.stitcher.ads;


import br.com.minissai.stitcher.web.AdResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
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
    private final MeterRegistry registry;
    public AdServiceAdProvider(@Qualifier("adServiceRestClient") RestClient client, @Qualifier("fixedAdProvider") AdProvider fallback, MeterRegistry registry) {
        this.client = client;
        this.fallback = fallback;
        this.registry = registry;
    }

    public List<Ad> adsFor(AdBreakRequest request) {
        Timer.Sample sample = Timer.start(registry);
        try {
            AdResponse response = client.get()
                    .uri("/ads?channel={c}&maxDuration={d}",request.channel(),request.breakSeconds())
                    .retrieve()
                    .body(AdResponse.class);

            if (response == null || response.ads() == null || response.ads().isEmpty()) {
                log.warn("AdService indisponível para o canal {}, usando fallback: {}", request.channel(), "serviço não retornou");

                sample.stop(registry.timer("ad.service.call", "outcome", "empty"));
                registry.counter("ad.service.fallback", "reason", "empty").increment();
                return  fallback.adsFor(request);
            }
            log.info("AdService devolveu {} anúncio(s) para o canal {}", response.ads().size(), request.channel());
            sample.stop(registry.timer("ad.service.call", "outcome", "success"));
            return response.ads();
        } catch (RestClientException e) {
            log.warn("AdService indisponível para o canal {}, usando fallback: {}", request.channel(), e.getMessage());
            sample.stop(registry.timer("ad.service.call", "outcome", "error"));
            registry.counter("ad.service.fallback", "reason", "error").increment();
            return fallback.adsFor(request);
        }
    }

}
