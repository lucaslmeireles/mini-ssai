package br.com.minissai.stitcher.web;

import br.com.minissai.stitcher.ads.Ad;

import java.util.List;

public record AdResponse(List<Ad> ads) {}