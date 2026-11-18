package br.com.minissai.stitcher.ads;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Component
public class TimelineService {


    public List<TimelineSegment> createAdBreak(List<Ad> ads) {
        return ads.stream().flatMap(this::fromAd).toList();
    }

    private Stream<TimelineSegment> fromAd(Ad ad) {
        List<AdSegment> segments = ad.segments();
        return IntStream.range(0, segments.size())
                .mapToObj(i -> new TimelineSegment(segments.get(i), i == 0));
    }

}
