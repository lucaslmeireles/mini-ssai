package br.com.minissai.ads.catalog;

import br.com.minissai.ads.catalog.exceptions.InvalidCatalogException;
import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record CampaignFileEntry(
        String id,
        Ad ad,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Integer budget,
        List<AdSegment> segments,
        Set<String> allowedChannels
) {

    public Campaign toCampaign() {
        if (id == null || id.isBlank()) {
            throw new InvalidCatalogException("invalid id");
        }
        if (ad == null) {
            throw new InvalidCatalogException("campaign " + id + ": ad not found");
        }
        if (segments == null || segments.isEmpty()) {
            throw new InvalidCatalogException("campaign " + id + ": empty segments");
        }
        if (startDate == null || endDate == null || !endDate.isAfter(startDate)) {
            throw new InvalidCatalogException("campaign " + id + ": date invalid");
        }

        return new Campaign(id, ad, startDate, endDate, budget, List.copyOf(segments), allowedChannels);
    }
}