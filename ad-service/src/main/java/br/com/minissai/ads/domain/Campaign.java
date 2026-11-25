package br.com.minissai.ads.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record Campaign(
        String id,
        Ad ad,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Integer budget,
        List<AdSegment> segments,
        Set<String> allowedChannels
){
    public Campaign {
        allowedChannels = allowedChannels == null ? Set.of() : Set.copyOf(allowedChannels);
    }
    public Duration duration() {
        double seconds = segments.stream()
                .mapToDouble(AdSegment::duration)
                .sum();
        return Duration.ofMillis(Math.round(seconds * 1000));
    }

    public boolean allowsChannel(String channel) {
        return allowedChannels.isEmpty() || allowedChannels.contains(channel);
    }
}
