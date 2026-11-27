package br.com.minissai.stitcher.web;

import br.com.minissai.stitcher.ads.Ad;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AdResponse(List<Ad> ads) {}