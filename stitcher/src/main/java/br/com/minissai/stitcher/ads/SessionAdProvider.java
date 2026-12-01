package br.com.minissai.stitcher.ads;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
@Primary
@Component
public class SessionAdProvider implements  AdProvider{
    static final Duration TTL = Duration.ofMinutes(2);
    private final AdProvider delegate;
    private final Cache<String, List<Ad>> cache;

    @Autowired
    public SessionAdProvider(@Qualifier("adServiceAdProvider") AdProvider adServiceAdProvider) {
        this(adServiceAdProvider, Ticker.systemTicker());
    }

    SessionAdProvider(AdProvider delegate, Ticker ticker) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .maximumSize(1000)
                .expireAfterWrite(TTL)
                .ticker(ticker)
                .build();
    }


    @Override
    public List<Ad> adsFor(AdBreakRequest request) {
        BreakKey breakKey = new BreakKey(request.channel(), request.viewerId(),request.breakId());
        return cache.get(breakKey.getKey(), k -> delegate.adsFor(request));
    }


}
