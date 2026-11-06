package br.com.minissai.stitcher;


import br.com.minissai.stitcher.manifest.SegementUrlRewriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.util.Assert;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@TestPropertySource(properties = {
        "stitcher.origin-url=http://localhost:8000"
})
public class SegmentUrlRewriterTest {

    private final SegementUrlRewriter segementUrlRewriter = new SegementUrlRewriter();

    @Test
    @DisplayName("deve retornar o canal acrescido da url")
    public void mustReturnChannelWIthURL() {
        String channelWithUrl = segementUrlRewriter.rewrite("canal13.ts");
        assertThat(channelWithUrl).startsWith("http://localhost:8000");
    }
}
