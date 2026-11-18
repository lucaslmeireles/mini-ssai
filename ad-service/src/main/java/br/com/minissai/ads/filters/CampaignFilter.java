package br.com.minissai.ads.filters;

import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;

public interface CampaignFilter {
    boolean accepts(Campaign campaign, AdRequest request);
}
