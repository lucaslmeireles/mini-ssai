package br.com.minissai.ads.web.dto;

import br.com.minissai.ads.domain.AdRequest;
import jakarta.validation.constraints.*;

import java.time.Duration;
import java.util.UUID;

public record AdsQuery(
        @NotBlank String channel,
        @NotNull @Positive @DecimalMax("600.0") Double maxDuration,
        @NotNull UUID viewerId
) {
    public AdRequest toRequest() {
        return new AdRequest(channel, viewerId, Duration.ofMillis(Math.round(maxDuration * 1000)));
    }
}