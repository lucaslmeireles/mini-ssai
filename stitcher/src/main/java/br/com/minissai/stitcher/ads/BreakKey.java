package br.com.minissai.stitcher.ads;


import java.util.UUID;

public record BreakKey(String channel, UUID viewerId, String breakId) {
    public String getKey() {
        return channel + viewerId.toString() + breakId;
    }
}
