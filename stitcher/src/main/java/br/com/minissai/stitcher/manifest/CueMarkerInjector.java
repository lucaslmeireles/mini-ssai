package br.com.minissai.stitcher.manifest;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class CueMarkerInjector {

    private SegementUrlRewriter segementUrlRewriter;

    public CueMarkerInjector(SegementUrlRewriter segementUrlRewriter) {
        this.segementUrlRewriter = segementUrlRewriter;
    }
    private static final int CYCLE_SEGMENTS = 30;
    private static final int BREAK_SEGMENTS = 8;

    public static List<String> readFile() throws IOException {
        List<String> wordList = new ArrayList<String>();
        Path file = Path.of(System.getProperty("user.home"), "mini-ssai", "live", "canal.m3u8");
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
                wordList.add(line);
            }
        }
        return wordList;
    }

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
                    if (mediaSeqMod30 == 0) {
                        result.add(pushCueOut(BREAK_SEGMENTS*targetDuration));
                    }
                    if (mediaSeqMod30 == BREAK_SEGMENTS) {
                        result.add(pushCueIn());
                    }
                    if (mediaSeqMod30 >= 1 && mediaSeqMod30 <=7){
                        result.add(pushCueOutCont(mediaSeqMod30*targetDuration, BREAK_SEGMENTS*targetDuration));
                    }
                }
                mediaSequence++;
            }
            if (!line.startsWith("#")) {
                if (!line.startsWith("http")) {
                    result.add(segementUrlRewriter.rewrite(line));
                }
            } else {
                result.add(line);
            }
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


}
