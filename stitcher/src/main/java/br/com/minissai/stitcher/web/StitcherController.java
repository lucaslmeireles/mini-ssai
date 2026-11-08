package br.com.minissai.stitcher.web;

import br.com.minissai.stitcher.ads.FixedAdProvider;
import br.com.minissai.stitcher.manifest.AdSplicer;
import br.com.minissai.stitcher.manifest.CueMarkerInjector;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.List;

@CrossOrigin
@RestController
public class StitcherController {

    private final CueMarkerInjector cueMarkerInjector;
    private final AdSplicer splicer;
    private final FixedAdProvider provider;
    private final RestClient restClient = RestClient.create("http://localhost:8000");
    public StitcherController(CueMarkerInjector cueMarkerInjector, AdSplicer splicer, FixedAdProvider provider
    ) {
        this.cueMarkerInjector = cueMarkerInjector;
        this.splicer = splicer;
        this.provider = provider;
    }
    @GetMapping("/live/{channel}/manifest.m3u8")
    public ResponseEntity<String> getManifest(@PathVariable("channel") String channel) {
        String original = restClient.get()
                .uri("/{channel}.m3u8", channel)
                .retrieve()
                .body(String.class);
        List<String> lines = original.lines().toList();

        String manifest = String.join("\n", splicer.splice(cueMarkerInjector.inject(lines), provider.adsFor(channel))) + "\n";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"))
                .body(manifest);
    }
}
