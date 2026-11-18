package br.com.minissai.ads.selection;

import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Component
public class GreedySelector implements CampaignSelector{
    @Override
    public List<Campaign> select(List<Campaign> candidates, Duration maxDuration) {
        List<Campaign> selected = new ArrayList<>();
        Duration duration = Duration.ZERO;
        for (Campaign candidate: candidates) {
            Duration subDuration = duration.plus(candidate.duration());
            if (subDuration.compareTo(maxDuration) > 0) {
                continue;
            }
            selected.add(candidate);
            duration = subDuration;
        }
        return selected;
    }
}
