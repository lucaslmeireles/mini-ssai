package br.com.minissai.ads.catalog;

import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Component
public class FixedAdProvider implements CampaignProvider{

    public List<Campaign> adsFor() {
        return Collections.singletonList(
                new Campaign("1", new Ad("1", "Coca Cola"),
                        LocalDateTime.now(),
                        LocalDateTime.now().plusHours(5),
                        1500,
                        List.of(new AdSegment("ads/ad1/ad1_0.ts", 4),
                                new AdSegment("ads/ad1/ad1_1.ts", 4),
                                new AdSegment("ads/ad1/ad1_2.ts", 4),
                                new AdSegment("ads/ad1/ad1_3.ts", 4))));
    }


}
