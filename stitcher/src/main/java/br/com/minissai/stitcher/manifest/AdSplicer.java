package br.com.minissai.stitcher.manifest;

import br.com.minissai.stitcher.ads.AdBreakRequest;
import br.com.minissai.stitcher.ads.AdProvider;
import br.com.minissai.stitcher.ads.TimelineSegment;
import br.com.minissai.stitcher.ads.TimelineService;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AdSplicer {

    private static final Pattern CUE_OUT_CONT =
            Pattern.compile("#EXT-X-CUE-OUT-CONT:(\\d+(?:\\.\\d+)?)/(\\d+(?:\\.\\d+)?)");

    private static final Pattern CUE_OUT_DURATION =
            Pattern.compile("#EXT-X-CUE-OUT:DURATION=(\\d+(?:\\.\\d+)?)");

    private final TimelineService timelineService;
    private final DiscontinuityTracker tracker;

    public AdSplicer(TimelineService timelineService, DiscontinuityTracker tracker) {
        this.timelineService = timelineService;
        this.tracker = tracker;
    }

    public List<String> splice(List<String> manifest, AdProvider provider, String channel, UUID viewerId) {
        int targetDuration = 0;
        int mediaSequence = 0;
        int segmentSeen = 0;
        int discontinuityLineId = 0;
        int discontinuitySequence = 0;
        Set<Integer> stitches = new HashSet<>();
        boolean afterAd = false;
        boolean fetchedAdProvider = false;
        double timeElapsed = -1;
        Set<Integer> window = Set.of();
        String extinfLine = "";
        List<TimelineSegment> timelineSegments = new ArrayList<>();

        List<String> result = new ArrayList<>();
        for (String line : manifest) {
            Matcher mCont = CUE_OUT_CONT.matcher(line);
            Matcher mDuration = CUE_OUT_DURATION.matcher(line);
            if (line.startsWith("#EXT-X-TARGETDURATION:")) {
                String targetDurationNumber = line.replace("#EXT-X-TARGETDURATION:", "").strip();
                targetDuration = Integer.parseInt(targetDurationNumber);
                result.add(line);

            } else if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                String mediaSequenceStr = line.replace("#EXT-X-MEDIA-SEQUENCE:", "").strip();
                mediaSequence = Integer.parseInt(mediaSequenceStr);
                result.add(line);
                discontinuityLineId = result.size();
                window = this.tracker.getWindow(viewerId, channel);

            } else if (line.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE:")) {
                String discontinuitySequenceStr = line.replace("#EXT-X-DISCONTINUITY-SEQUENCE:", "").strip();
                discontinuitySequence = Integer.parseInt(discontinuitySequenceStr);
            } else if (mDuration.matches()) {
                double adBreakTime = Double.parseDouble(mDuration.group(1));
                timelineSegments = timelineService.createAdBreak(provider.adsFor(makeRequest(channel, adBreakTime, viewerId, mediaSequence, segmentSeen, timeElapsed, targetDuration)));
                fetchedAdProvider = true;
                timeElapsed = 0;
            } else if (mCont.matches()) {
                timeElapsed = Double.parseDouble(mCont.group(1));
                if (!fetchedAdProvider) {
                    double adBreakTime = Double.parseDouble(mCont.group(2));
                    timelineSegments = timelineService.createAdBreak(provider.adsFor(makeRequest(channel, adBreakTime, viewerId, mediaSequence, segmentSeen, timeElapsed, targetDuration)));
                    fetchedAdProvider = true;
                }

            } else if (line.startsWith("#EXT-X-CUE-IN")) {
                timeElapsed = -1;
                fetchedAdProvider = false;
            } else if (line.startsWith("#EXTINF")) {
                extinfLine = line;
            } else if (line.startsWith("#")) {
                result.add(line);          // EXTM3U, VERSION, MEDIA-SEQUENCE...
            } else {
                int idx = timeElapsed >= 0 ? (int) (timeElapsed / targetDuration) : -1;
                boolean hasAds = idx >= 0 && idx < timelineSegments.size();
                if (hasAds) {
                    TimelineSegment segment = timelineSegments.get(idx);
                    if (segment.startsAd()) {
                        result.add("#EXT-X-DISCONTINUITY");
                        stitches.add(segmentSeen + mediaSequence);
                    }
                    result.add("#EXTINF:" + String.format(Locale.ROOT, "%.6f", segment.segment().duration()) + ",");
                    result.add(segment.segment().url());
                    afterAd = true;

                } else {
                    
                    if (afterAd || window.contains(mediaSequence+segmentSeen)) {
                        result.add("#EXT-X-DISCONTINUITY");
                        stitches.add(segmentSeen + mediaSequence);
                        afterAd = false;
                    }
                    result.add(extinfLine);
                    result.add(line);
                }
                timeElapsed = -1;
                segmentSeen+=1;

            }

        }
        if (discontinuityLineId > 0) {
            String line;
            int discontinuitySequenceFromCache = registerAndCountPassed(viewerId, channel, mediaSequence, stitches);

            line = String.format("#EXT-X-DISCONTINUITY-SEQUENCE:%d", discontinuitySequence + discontinuitySequenceFromCache);

            result.add(discontinuityLineId, line);
        }

        return result;
    }

    private AdBreakRequest makeRequest(String channel, double breakSeconds, UUID viewerId,
                                       int mediaSequence, int segmentsSeen,
                                       double elapsed, int targetDuration) {
        long passed = Math.round(elapsed / targetDuration);   // round, não (int)
        long breakId = mediaSequence + segmentsSeen - passed;
        return new AdBreakRequest(channel, breakSeconds, viewerId, String.valueOf(breakId));
    }

    private int registerAndCountPassed(UUID viewerId, String channel, int mediaSequence, Set<Integer> stitches) {
         return this.tracker.getDiscontinuitySequenceFor(viewerId, channel, mediaSequence, stitches).passed();

    }

}
