package br.com.minissai.ads.catalog;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

public class FixedAdProviderTest {
    private static final LocalDateTime NOW =
            LocalDateTime.of(2026, 12, 17, 10, 0, 0);

    List<Campaign> campaignList = List.of(
            new Campaign("1", new Ad("1", "Coca Cola"),
                    NOW,
                    NOW.plusHours(5),
                    1500,
                    List.of(new AdSegment("ads/ad1/ad1_0.ts", 4),
                            new AdSegment("ads/ad1/ad1_1.ts", 4),
                            new AdSegment("ads/ad1/ad1_2.ts", 4),
                            new AdSegment("ads/ad1/ad1_3.ts", 4)),
                    Set.of("canal1")),

            new Campaign("2", new Ad("2", "Pepsi"),
                    NOW,
                    NOW.plusHours(5),
                    1500,
                    List.of(new AdSegment("ads/ad2/ad2_0.ts", 4),
                            new AdSegment("ads/ad2/ad2_1.ts", 4),
                            new AdSegment("ads/ad2/ad2_2.ts", 4),
                            new AdSegment("ads/ad2/ad2_3.ts", 4)),
                    Set.of("canal1"))
    );
    @Test
    void fixedAdProviderDeveRetornarOsMesmosAnuncios() {
        var provider = new FixedAdProvider(Clock.fixed(
                Instant.parse("2026-12-17T10:00:00Z"),
                ZoneOffset.UTC
        ));
        var results = provider.adsFor();
        assertThat(results.getFirst()).isEqualTo(campaignList.getFirst());
        assertThat(results.getLast()).isEqualTo(campaignList.getLast());
    }
}
