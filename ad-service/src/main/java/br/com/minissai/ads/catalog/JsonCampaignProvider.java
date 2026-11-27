package br.com.minissai.ads.catalog;

import br.com.minissai.ads.catalog.exceptions.InvalidCatalogException;
import br.com.minissai.ads.config.SegmentRules;
import br.com.minissai.ads.domain.Campaign;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "ad-service.catalog.type", havingValue = "json", matchIfMissing = true)
public class JsonCampaignProvider implements CampaignProvider{
    private static final Logger log = LoggerFactory.getLogger(JsonCampaignProvider.class);
    private final List<Campaign> campaigns;
    private static final double TOLERANCE_SECONDS = 0.5;
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();
    public JsonCampaignProvider(
            @Value("${ad-service.catalog.path:classpath:campaigns.json}") Resource resource,
            @Value("${ad-service.segment-target-seconds}") double targetSeconds) {
        SegmentRules rules = new SegmentRules(targetSeconds, TOLERANCE_SECONDS);
        this.campaigns = load(resource, MAPPER, rules);
    }

    @Override
    public List<Campaign> adsFor() {
        return campaigns;
    }

    private static List<Campaign> load(Resource resource, ObjectMapper mapper, SegmentRules rules) {
        if (!resource.exists()) {
            throw new InvalidCatalogException("Catalog not found: " + resource);
        }
        try (InputStream in = resource.getInputStream()) {
            List<CampaignFileEntry> entries =
                    mapper.readValue(in, new TypeReference<List<CampaignFileEntry>>() {});
            return toCampaigns(entries, rules);
        } catch (IOException | JacksonException e) {
            throw new InvalidCatalogException("Can not read catalog: " + resource);
        }
    }
    private static List<Campaign> toCampaigns(List<CampaignFileEntry> entries, SegmentRules rules) {
        List<Campaign> campaigns = entries.stream()
                .map(entry -> entry.toCampaign(rules))
                .toList();
        Set<String> seen = new HashSet<>();
        for (Campaign campaign : campaigns) {
            if (!seen.add(campaign.id())) {
                throw new InvalidCatalogException("Duplicated campaign id: " + campaign.id());
            }
        }
        log.info("Converted: {} ads from json file", campaigns.size());
        return campaigns;
    }
}
