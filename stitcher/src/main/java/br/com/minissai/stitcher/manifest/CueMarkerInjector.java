package br.com.minissai.stitcher.manifest;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class CueMarkerInjector {

    private final SegmentUrlRewriter segmentUrlRewriter;

    public CueMarkerInjector(SegmentUrlRewriter segmentUrlRewriter) {
        this.segmentUrlRewriter = segmentUrlRewriter;
    }
    private static final int CYCLE_SEGMENTS = 30;
    private static final int BREAK_SEGMENTS = 8;


    public List<String> inject(List<String> manifest) {
        int mediaSequence = 0;
        int targetDuration = 0;
        List<String> result = new ArrayList<>();
        for (int i = 0; i < manifest.size(); i++) {
            String line = manifest.get(i);
            if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                String sequenceNumber = line.replace("#EXT-X-MEDIA-SEQUENCE:", "").strip();
                mediaSequence = Integer.parseInt(sequenceNumber);
            }
            if (line.startsWith("#EXT-X-TARGETDURATION:")) {
                String targetDurationNumber = line.replace("#EXT-X-TARGETDURATION:", "").strip();
                targetDuration = Integer.parseInt(targetDurationNumber);
            }
            if (line.startsWith("#EXTINF")) {
                if (i + 1 < manifest.size() && !manifest.get(i + 1).startsWith("#")) {
                    int mediaSeqMod30 = mediaSequence % CYCLE_SEGMENTS;
                    int cycle = mediaSequence / CYCLE_SEGMENTS;
                    int breakSegments = breakSegmentsFor(cycle);
                    if (mediaSeqMod30 == 0 && mediaSequence > 0) {
                        result.add(pushCueOut(breakSegments*targetDuration));
                    }
                    if (mediaSeqMod30 == breakSegments) {
                        result.add(pushCueIn());
                    }
                    if (mediaSeqMod30 >= 1 && mediaSeqMod30 < breakSegments){
                        result.add(pushCueOutCont(mediaSeqMod30*targetDuration, breakSegments*targetDuration));
                    }
                }
                mediaSequence++;
            }
            result.add(line);
        }
        return result;
    }

    public String pushCueIn(){
        return "#EXT-X-CUE-IN";
    }

    public String pushCueOutCont(int timeElapsed, int adTime){
        return "#EXT-X-CUE-OUT-CONT:" + timeElapsed + "/" + adTime;
    }

    public String pushCueOut(int seconds){
        return "#EXT-X-CUE-OUT:DURATION=" + seconds;
    }

    public int breakSegmentsFor(int cycle) {
        int seed = cycle * 758456;
        return new Random(seed).nextInt(1,5) * 4;
    }


}
