package br.com.minissai.stitcher.manifest;

import br.com.minissai.stitcher.ads.AdProvider;
import br.com.minissai.stitcher.ads.TimelineSegment;
import br.com.minissai.stitcher.ads.TimelineService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AdSplicer {

    private static final Pattern CUE_OUT_CONT =
            Pattern.compile("#EXT-X-CUE-OUT-CONT:(\\d+(?:\\.\\d+)?)/(\\d+(?:\\.\\d+)?)");

    private static final Pattern CUE_OUT_DURATION =
            Pattern.compile("#EXT-X-CUE-OUT:DURATION=(\\d+(?:\\.\\d+)?)");

    private final TimelineService timelineService;

    public AdSplicer(TimelineService timelineService) {
        this.timelineService = timelineService;
    }

    public List<String> splice(List<String> manifest, AdProvider provider, String channel) {
        int targetDuration = 0;
        boolean afterAd = false;
        boolean fetchedAdProvider = false;
        double timeElapsed = -1;
        String extinfLine = "";
        List<TimelineSegment> timelineSegments = new ArrayList<>();

        List<String> result = new ArrayList<>();
        for (int i = 0; i < manifest.size(); i++) {
            String line = manifest.get(i);
            Matcher mCont = CUE_OUT_CONT.matcher(line);
            Matcher mDuration = CUE_OUT_DURATION.matcher(line);
            if (line.startsWith("#EXT-X-TARGETDURATION:")) {
                String targetDurationNumber = line.replace("#EXT-X-TARGETDURATION:", "").strip();
                targetDuration = Integer.parseInt(targetDurationNumber);
                result.add(line);
            } else if (mDuration.matches()) {
                //Pegar a duration e aqui fazer o popu dos ads
                double adBreakTime = Double.parseDouble(mDuration.group(1));
                timelineSegments = timelineService.createAdBreak(provider.adsFor(channel,adBreakTime));
                //Fecth no ads, guardar esses ads, a gente determina nosso timelinesegment
                fetchedAdProvider = true;
                timeElapsed = 0;
            } else if (mCont.matches()) {
                if (!fetchedAdProvider) {
                    double adBreakTime = Double.parseDouble(mCont.group(2));
                    timelineSegments = timelineService.createAdBreak(provider.adsFor(channel,adBreakTime));
                    fetchedAdProvider = true;
                }
                timeElapsed = Double.parseDouble(mCont.group(1));
            } else if (line.startsWith("#EXT-X-CUE-IN")) {

                //Apenas consome a linha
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
                    }
                    result.add("#EXTINF:" + String.format(Locale.ROOT, "%.6f", segment.segment().duration()) + ",");
                    result.add(segment.segment().url());
                    afterAd = true;
                } else {
                    if (afterAd) {
                        result.add("#EXT-X-DISCONTINUITY");
                        afterAd = false;
                    }
                    result.add(extinfLine);
                    result.add(line);
                }
                timeElapsed = -1;
                }

        }
        return result;
    }


}
