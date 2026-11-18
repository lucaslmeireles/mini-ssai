package br.com.minissai.ads.filters;

import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class PeriodFilter implements CampaignFilter{

    private final Clock clock;


    public PeriodFilter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean accepts(Campaign campaign, AdRequest request) {
        var now = LocalDateTime.now(clock);
        return campaign.endDate().isAfter(now) && campaign.startDate().isBefore(now);
    }
}
