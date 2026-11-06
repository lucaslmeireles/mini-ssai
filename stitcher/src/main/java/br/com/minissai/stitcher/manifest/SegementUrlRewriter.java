package br.com.minissai.stitcher.manifest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SegementUrlRewriter {
    @Value("${stitcher.origin-url}")
    private String originUrl;

    public String rewrite(String segment) {
        return originUrl + "/" + segment;
    }
}
