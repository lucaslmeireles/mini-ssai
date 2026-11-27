package br.com.minissai.ads.catalog;

import br.com.minissai.ads.catalog.exceptions.InvalidCatalogException;
import br.com.minissai.ads.config.SegmentRules;
import br.com.minissai.ads.domain.Ad;
import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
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

    public Campaign toCampaign(SegmentRules rules) {
        if (id == null || id.isBlank()) {
            throw new InvalidCatalogException("invalid id");
        }
        if (ad == null) {
            throw new InvalidCatalogException("campaign " + id + ": ad not found");
        }
        if (segments == null || segments.isEmpty()) {
            throw new InvalidCatalogException("campaign " + id + ": empty segments");
        }
        validateSegments(rules);
        if (startDate == null || endDate == null || !endDate.isAfter(startDate)) {
            throw new InvalidCatalogException("campaign " + id + ": date invalid");
        }

        return new Campaign(id, ad, startDate, endDate, budget, List.copyOf(segments), allowedChannels);
    }


    private void validateSegments(SegmentRules rules) {
        double min = rules.targetSeconds() - rules.toleranceSeconds();
        double max = rules.targetSeconds() + rules.toleranceSeconds();
        int last = segments.size() - 1;

        for (int i = 0; i < segments.size(); i++) {
            AdSegment segment = segments.get(i);
            if (segment == null) {
                throw new InvalidCatalogException("campaign " + id + ": segment " + i + " is null");
            }
            double duration = segment.duration();
            boolean invalid = duration <= 0
                    || duration >= max                 // 4.5 arredonda para 5: passa do target
                    || (i != last && duration < min);  // só o último pode ser mais curto
            if (invalid) {
                throw new InvalidCatalogException(String.format(Locale.ROOT,
                        "campaign %s: segment %d has %.2fs, expected between %.2fs and %.2fs (only the last may be shorter)",
                        id, i, duration, min, max));
            }
        }
    }
}