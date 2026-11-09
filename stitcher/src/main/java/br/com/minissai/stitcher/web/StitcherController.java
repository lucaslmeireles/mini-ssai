package br.com.minissai.stitcher.web;


import br.com.minissai.stitcher.manifest.ManifestService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;


import java.util.List;

@CrossOrigin
@RestController
public class StitcherController {

    private final ManifestService manifestService;

    public StitcherController(ManifestService manifestService
    ) {
        this.manifestService = manifestService;
    }
    @GetMapping("/live/{channel}/manifest.m3u8")
    public ResponseEntity<String> getManifest(@PathVariable("channel") String channel) {
        String manifest = manifestService.stitchManifest(channel);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"))
                .body(manifest);
    }
}
