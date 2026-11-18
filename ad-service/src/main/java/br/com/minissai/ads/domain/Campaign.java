package br.com.minissai.ads.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public record Campaign(
        String id,
        Ad ad,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Integer budget,
        List<AdSegment> segments
){
    public Duration duration() {
        double seconds = segments.stream()
                .mapToDouble(AdSegment::duration)
                .sum();
        return Duration.ofMillis(Math.round(seconds * 1000));
    }
}
