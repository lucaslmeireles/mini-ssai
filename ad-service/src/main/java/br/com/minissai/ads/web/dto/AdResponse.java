package br.com.minissai.ads.web.dto;

import br.com.minissai.ads.domain.AdSegment;
import br.com.minissai.ads.domain.Campaign;

import java.time.Duration;
import java.util.List;

public record AdResponse(double totalDuration, List<AdItem> ads) {

    public record AdItem(String id, String campaignId, List<SegmentItem> segments) {}

    public record SegmentItem(String url, double duration) {}

    public static AdResponse from(List<Campaign> campaigns) {
        List<AdItem> ads = campaigns.stream().map(AdResponse::toAdItem).toList();
        double totalDuration = campaigns.stream().map(Campaign::duration).mapToLong(Duration::toMillis).sum() / 1000.0;
        return new AdResponse(totalDuration, ads);
    }

    private static AdItem toAdItem(Campaign campaign) {
        return new AdItem(campaign.ad().id(),campaign.id(), campaign.segments().stream().map(AdResponse::toSegmentItem).toList());
    }

    private static SegmentItem toSegmentItem(AdSegment segment) {
        return new SegmentItem(segment.url(), segment.duration());
    }
}