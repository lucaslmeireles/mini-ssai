package br.com.minissai.stitcher.ads;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class AdServiceConfig {

    @Bean
    public RestClient adServiceRestClient(
            @Value("${stitcher.ad-service.url}") String url,
            @Value("${stitcher.ad-service.timeout-ms}") int timeoutMs
    ) {
        if (!url.startsWith("http")) {
            throw new RuntimeException("Ad Service URL not defined");
        }
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));

        return RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }
}
