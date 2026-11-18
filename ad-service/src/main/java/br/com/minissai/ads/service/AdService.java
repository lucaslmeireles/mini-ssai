package br.com.minissai.ads.service;

import br.com.minissai.ads.domain.AdRequest;
import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.catalog.CampaignProvider;
import br.com.minissai.ads.filters.CampaignFilter;
import br.com.minissai.ads.selection.CampaignSelector;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdService {

    private final CampaignProvider provider;
    private final List<CampaignFilter> filters;
    private final CampaignSelector selector;
    public AdService (CampaignProvider provider, List<CampaignFilter> filters, CampaignSelector selector) {
        this.provider = provider;
        this.filters = filters;
        this.selector = selector;
    }

    public List<Campaign> getAds(AdRequest request) {
        List<Campaign> eligible = provider.adsFor().stream()
                .filter(campaign -> acceptedByAllFilters(campaign, request))
                .toList();
        return selector.select(eligible, request.maxDuration());
    }

    private boolean acceptedByAllFilters(Campaign campaign, AdRequest request) {
        return filters.stream().allMatch(f -> f.accepts(campaign, request));
    }


}
