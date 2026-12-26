package br.com.minissai.ads.selection;

import br.com.minissai.ads.domain.Campaign;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class GreedySelector implements CampaignSelector{
    @Override
    public List<Campaign> select(List<Campaign> candidates, Duration maxDuration) {
        List<Campaign> selected = new ArrayList<>();
        Duration duration = Duration.ZERO;
        ArrayList<Campaign> options = new ArrayList<>(candidates);
        Collections.shuffle(options);
        for (Campaign candidate: options) {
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
