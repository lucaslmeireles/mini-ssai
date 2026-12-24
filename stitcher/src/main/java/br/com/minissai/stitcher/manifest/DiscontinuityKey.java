package br.com.minissai.stitcher.manifest;

import java.util.UUID;

public record DiscontinuityKey(String channel, UUID viewerId) {
}
