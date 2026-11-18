package br.com.minissai.stitcher.manifest;

import br.com.minissai.stitcher.ads.AdProvider;
import br.com.minissai.stitcher.ads.FixedAdProvider;
import br.com.minissai.stitcher.manifest.exceptions.EmptyManifestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ManifestService {
    private final CueMarkerInjector cueMarkerInjector;
    private final AdSplicer splicer;
    private final AdProvider provider;
    private final SegmentUrlRewriter rewriter;
    private final OriginClient restClient;

    public ManifestService(CueMarkerInjector cueMarkerInjector,
                           AdSplicer splicer,
                           AdProvider provider,
                           SegmentUrlRewriter rewriter,
                           OriginClient restClient
    ) {
        this.cueMarkerInjector = cueMarkerInjector;
        this.splicer = splicer;
        this.provider = provider;
        this.rewriter = rewriter;
        this.restClient = restClient;
    }

    public String stitchManifest(String channel) {
        String original = restClient.fetchManifest(channel);

        if (original == null || original.isBlank()) {
            throw new EmptyManifestException();
        }

        List<String> lines = original.lines().toList();
        List<String> withCues = cueMarkerInjector.inject(lines);
        List<String> withAds  = splicer.splice(withCues, provider, channel);
        List<String> rewritten = rewriter.rewriteAll(withAds);

        return String.join("\n", rewritten) + "\n";
    }
}
