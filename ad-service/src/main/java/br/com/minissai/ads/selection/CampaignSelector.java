package br.com.minissai.ads.selection;

import br.com.minissai.ads.domain.Campaign;

import java.time.Duration;
import java.util.List;

public interface CampaignSelector {
    List<Campaign> select(List<Campaign> candidates, Duration maxDuration);
}
