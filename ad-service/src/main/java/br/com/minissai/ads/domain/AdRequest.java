package br.com.minissai.ads.domain;

import java.time.Duration;

public record AdRequest(String channel, String viewerId, Duration maxDuration) {}