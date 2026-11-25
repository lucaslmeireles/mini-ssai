package br.com.minissai.ads.filters;

import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

@Component
public class ChannelFilter implements CampaignFilter{
    @Override
    public boolean accepts(Campaign campaign, AdRequest request) {
        return campaign.allowsChannel(request.channel());
    }
}
