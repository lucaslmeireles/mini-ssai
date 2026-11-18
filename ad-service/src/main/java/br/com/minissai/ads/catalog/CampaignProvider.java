package br.com.minissai.ads.catalog;

import br.com.minissai.ads.domain.Campaign;

import java.util.List;

public interface CampaignProvider {
    List<Campaign> adsFor();
}
