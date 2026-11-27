package br.com.minissai.stitcher.ads;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AdSegment(String url, double duration) {}
