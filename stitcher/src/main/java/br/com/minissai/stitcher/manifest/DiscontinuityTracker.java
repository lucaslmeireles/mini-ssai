package br.com.minissai.stitcher.manifest;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Component
public class DiscontinuityTracker {
    private final Cache<DiscontinuityKey, DiscontinuityState> cache;

    @Autowired
    public DiscontinuityTracker(MeterRegistry registry) {
        this(Ticker.systemTicker(), registry);
    }

    DiscontinuityTracker(Ticker ticker, MeterRegistry registry) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(1000)
                .ticker(ticker)
                .recordStats()
                .expireAfterAccess(Duration.ofMinutes(5))
                .build();

        CaffeineCacheMetrics.monitor(registry, this.cache, "discontinuity-tracker");
    }

    public DiscontinuityState getDiscontinuitySequenceFor(UUID viewerId, String channel, int mediaSequence, Set<Integer> stitches) {
        Set<Integer> onWindow = new HashSet<>();
        DiscontinuityKey key = getTrackerKey(viewerId, channel);

        return cache.asMap().compute(key, (k, val) -> {
            DiscontinuityState state = (val == null) ? createNewCacheEntry() : val;
            int passed = state.passed();
            onWindow.addAll(stitches);
            onWindow.addAll(state.onWindow());
            int sizeBeforeRemoveOldSegments = onWindow.size();
            onWindow.removeIf(stitch -> stitch < mediaSequence);
            int segmentsOutOfWindow = sizeBeforeRemoveOldSegments - onWindow.size();
            passed = passed + segmentsOutOfWindow;
            return new DiscontinuityState(onWindow, passed);
        });
    }

    public Set<Integer> getWindow(UUID viewerId, String channel) {
        DiscontinuityState state = cache.getIfPresent(getTrackerKey(viewerId, channel));
        if (state == null) {
            return Set.of();
        }
        return state.onWindow();
    }

    private DiscontinuityKey getTrackerKey(UUID viewerId, String channel) {
        return new DiscontinuityKey(channel, viewerId);
    }

    private DiscontinuityState createNewCacheEntry() {
        return new DiscontinuityState(new HashSet<>(),0);
    }

}
