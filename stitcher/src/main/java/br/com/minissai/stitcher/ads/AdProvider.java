package br.com.minissai.stitcher.ads;

import java.util.List;

public interface AdProvider {
    List<Ad> adsFor(String channel, double breakSeconds);
}