package br.com.minissai.stitcher.manifest;

import br.com.minissai.stitcher.manifest.exceptions.ChannelNotFoundException;
import br.com.minissai.stitcher.manifest.exceptions.OriginUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class HttpOriginClient implements OriginClient{
    private final RestClient restClient;

    public HttpOriginClient(@Value("${stitcher.origin-url}") String originUrl) {
        this.restClient = RestClient.create(originUrl);
    }

    @Override
    public String fetchManifest(String channel) {
        try {
            return restClient.get()
                    .uri("/{channel}.m3u8", channel)
                    .retrieve()
                    .body(String.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ChannelNotFoundException(channel);
        } catch (RestClientException e) {
            throw new OriginUnavailableException();
        }
    }
}
