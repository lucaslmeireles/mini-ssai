package br.com.minissai.stitcher.manifest;

import br.com.minissai.stitcher.ads.Ad;
import br.com.minissai.stitcher.ads.TimelineSegment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AdSplicer {

    private static final Pattern CUE_OUT_CONT = Pattern.compile("#EXT-X-CUE-OUT-CONT:(\\d+)/(\\d+)");
    private  static final Pattern CUE_OUT_DURATION = Pattern.compile("#EXT-X-CUE-OUT:DURATION=(\\d+)");
    public List<String> splice(List<String> manifest, List<Ad> ads) {
        int targetDuration = 0;
        boolean returnLive = false;
        int timeElapsed = -1;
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
                int adBreakTime = Integer.parseInt(mDuration.group(1));
                timelineSegments = populateAds(ads, adBreakTime);
                timeElapsed = 0;
            } else if (mCont.matches()) {
                if (timelineSegments.isEmpty()) {
                    timelineSegments = populateAds(ads, Integer.parseInt(mCont.group(2)));
                }
                timeElapsed = Integer.parseInt(mCont.group(1));
            } else if (line.startsWith("#EXT-X-CUE-IN")) {
                returnLive = true;
            } else if (line.startsWith("#EXTINF")) {
                extinfLine = line;
            } else if (line.startsWith("#")) {
                result.add(line);          // EXTM3U, VERSION, MEDIA-SEQUENCE...
            } else {
                    if (timeElapsed >= 0) {
                        int segmentIdx = timeElapsed / targetDuration;
                        TimelineSegment segment = timelineSegments.get(segmentIdx);
                        if (segment.startsAd()) {
                            result.add("#EXT-X-DISCONTINUITY");
                        }
                        result.add("#EXTINF:" + String.format(Locale.ROOT, "%.6f", segment.segment().duration()) + ",");
                        result.add(segment.segment().url());
                        timeElapsed = -1;
                    } else {
                        if (returnLive) {
                            result.add("#EXT-X-DISCONTINUITY");
                            returnLive = false;
                        }
                        result.add(extinfLine);
                        result.add(line);
                    }
                }

        }
        return result;
    }


    private List<TimelineSegment> populateAds(List<Ad> ads, int adBreakDuration) {
        List<TimelineSegment> timelineSegments = new ArrayList<>();
        double totalDuration = 0;
        for (Ad ad: ads) {
            for (int i = 0; i < ad.segments().size(); i++) {
                    timelineSegments.add(new TimelineSegment(ad.segments().get(i), i==0));
                    totalDuration += ad.segments().get(i).duration();
                    if (totalDuration >= adBreakDuration) {
                        return timelineSegments;
                    }
            }
        }

        return  timelineSegments;
    }
}
