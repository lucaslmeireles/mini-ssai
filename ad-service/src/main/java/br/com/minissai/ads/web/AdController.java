package br.com.minissai.ads.web;

import br.com.minissai.ads.domain.Campaign;
import br.com.minissai.ads.web.dto.AdResponse;
import br.com.minissai.ads.web.dto.AdsQuery;
import br.com.minissai.ads.service.AdService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("ads")
public class AdController {
    private final AdService service;

    public AdController(AdService service) {
        this.service = service;
    }

    @GetMapping("")
    public AdResponse getAds(@Valid AdsQuery query
    ) {
        List<Campaign> ads = service.getAds(query.toRequest("chumbado"));
        return AdResponse.from(ads);
    }
}
