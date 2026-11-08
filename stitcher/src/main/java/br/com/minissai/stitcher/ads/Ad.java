package br.com.minissai.stitcher.ads;

import java.util.List;

public record Ad(String id, List<AdSegment> segments) {
}
