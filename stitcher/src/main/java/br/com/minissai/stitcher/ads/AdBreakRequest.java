package br.com.minissai.stitcher.ads;

import java.util.UUID;

public record AdBreakRequest(String channel, double breakSeconds, UUID viewerId, String breakId) {
}
