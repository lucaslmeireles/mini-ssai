package br.com.minissai.stitcher.manifest;


import java.util.Set;

public record DiscontinuityState(Set<Integer> onWindow, int passed) {
}
