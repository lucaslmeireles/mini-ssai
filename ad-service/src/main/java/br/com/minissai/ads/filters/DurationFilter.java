package br.com.minissai.ads.filters;

import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

@Component
public class DurationFilter implements CampaignFilter{
    @Override
    public boolean accepts(Campaign campaign, AdRequest request) {
        return campaign.duration().compareTo(request.maxDuration()) <= 0 ;
    }
}
