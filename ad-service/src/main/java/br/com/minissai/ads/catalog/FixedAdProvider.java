package br.com.minissai.ads.catalog;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "ad-service.catalog.type", havingValue = "fixed")
public class FixedAdProvider implements CampaignProvider{
    Clock clock = Clock.systemDefaultZone();
    FixedAdProvider(Clock clock) {
        this.clock = clock;
    }
    public List<Campaign> adsFor() {
        LocalDateTime now = LocalDateTime.now(clock);
        return List.of(
                new Campaign("1", new Ad("1", "Coca Cola"),
                        now,
                        now.plusHours(5),
                        1500,
                        List.of(new AdSegment("ads/ad1/ad1_0.ts", 4),
                                new AdSegment("ads/ad1/ad1_1.ts", 4),
                                new AdSegment("ads/ad1/ad1_2.ts", 4),
                                new AdSegment("ads/ad1/ad1_3.ts", 4)),
                        Set.of("canal1")),

                new Campaign("2", new Ad("2", "Pepsi"),
                        now,
                        now.plusHours(5),
                        1500,
                        List.of(new AdSegment("ads/ad2/ad2_0.ts", 4),
                                new AdSegment("ads/ad2/ad2_1.ts", 4),
                                new AdSegment("ads/ad2/ad2_2.ts", 4),
                                new AdSegment("ads/ad2/ad2_3.ts", 4)),
                        Set.of("canal1"))
                );
    }


}
