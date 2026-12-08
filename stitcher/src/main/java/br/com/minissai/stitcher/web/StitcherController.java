package br.com.minissai.stitcher.web;


import br.com.minissai.stitcher.manifest.ManifestService;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;


@CrossOrigin
@RestController
public class StitcherController {

    private final ManifestService manifestService;

    public StitcherController(ManifestService manifestService
    ) {
        this.manifestService = manifestService;
    }
    @GetMapping("/live/{channel}/manifest.m3u8")
    public ResponseEntity<String> getManifest(@PathVariable("channel") String channel, @RequestParam(value = "viewerId", required = true) UUID viewerId) {
        try (MDC.MDCCloseable ignored = MDC.putCloseable("viewerId", viewerId.toString())) {
            String manifest = manifestService.stitchManifest(channel, viewerId);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"))
                    .body(manifest);
        }

    }
}
