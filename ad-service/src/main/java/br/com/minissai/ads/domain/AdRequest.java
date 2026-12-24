package br.com.minissai.ads.domain;

import java.time.Duration;
import java.util.UUID;

public record AdRequest(String channel, UUID viewerId, Duration maxDuration) {}