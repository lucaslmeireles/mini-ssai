package br.com.minissai.stitcher.ads;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Ad(String id, List<AdSegment> segments) {
}
