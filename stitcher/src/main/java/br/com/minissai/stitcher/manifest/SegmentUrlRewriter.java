package br.com.minissai.stitcher.manifest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SegmentUrlRewriter {
    private final String originUrl;
    public SegmentUrlRewriter(@Value("${stitcher.public.origin-url}") String originUrl) {
        this.originUrl = originUrl;
    }

    public String rewrite(String segment) {
        if (segment.isBlank()) {
            return segment;
        }
        if (segment.startsWith("http://") || segment.startsWith("https://")) {
            return segment;
        }
        if (segment.startsWith("/")) {
            segment = segment.replaceFirst("^/+", "");
        }
        String prefixUrl = originUrl.endsWith("/")
                ? originUrl.substring(0, originUrl.length() - 1)
                : originUrl;

        return prefixUrl + "/" + segment;
    }

    public List<String> rewriteAll(List<String> manifest) {
        List<String> result = new ArrayList<>();
        for (String line : manifest) {
            if (line.startsWith("#")) {
                result.add(line);
            } else {
                result.add(rewrite(line));
            }
        }
        return result;
    }
}
