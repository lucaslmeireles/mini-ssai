package br.com.minissai.stitcher.ads;


import br.com.minissai.stitcher.web.AdResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;


@Component
public class AdServiceAdProvider implements AdProvider{

    private static final Logger log = LoggerFactory.getLogger(AdServiceAdProvider.class);
    private static final List<String> FALLBACK_REASONS = List.of("error", "timeout", "empty");

    private final RestClient client;
    private final AdProvider fallback;
    private final MeterRegistry registry;
    public AdServiceAdProvider(@Qualifier("adServiceRestClient") RestClient client, @Qualifier("fixedAdProvider") AdProvider fallback, MeterRegistry registry) {
        this.client = client;
        this.fallback = fallback;
        this.registry = registry;
        FALLBACK_REASONS.forEach(r -> this.registry.counter("ad.service.fallback", "reason", r));
    }

    public List<Ad> adsFor(AdBreakRequest request) {
        Timer.Sample sample = Timer.start(registry);
        String outcome = "error";
        String reason = "error";
        List<Ad> ads = null;
        try {
            AdResponse response = client.get()
                    .uri("/ads?channel={c}&maxDuration={d}&viewerId={v}", request.channel(), request.breakSeconds(), request.viewerId())
                    .retrieve()
                    .body(AdResponse.class);

            if (response == null || response.ads() == null || response.ads().isEmpty()) {
                log.warn("AdService para o canal {}, usando fallback: {}", request.channel(), "serviço não retornou");
                outcome = "empty";
                reason = "empty";
            } else {
                log.info("AdService devolveu {} anúncio(s) para o canal {}", response.ads().size(), request.channel());
                outcome = "success";
                ads =  response.ads();
            }
        } catch (RestClientException e) {
            if (isTimeout(e)) {
                reason = "timeout";
            }
            log.warn("AdService indisponível para o canal {}, usando fallback: {}", request.channel(), e.getMostSpecificCause().toString());
        } finally {
            sample.stop(registry.timer("ad.service.call", "outcome", outcome));
        }

        if (ads != null) {
            return ads;
        }
        registry.counter("ad.service.fallback", "reason", reason).increment();
        return fallback.adsFor(request);
    }

    private static boolean isTimeout(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpTimeoutException || t instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
