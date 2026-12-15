package com.coradio.rotation.infrastructure.out.dj;

import com.coradio.rotation.domain.model.TrackInfo;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class RandomTrackSelection {

    public List<TrackInfo> randomSelect(List<TrackInfo> candidates, int count, Set<UUID> history) {

        List<TrackInfo> filteredCandidates = candidates.stream()
                .filter(trackInfo -> !history.contains(trackInfo.id()))
                .toList();

        if (filteredCandidates.isEmpty()) {
            return List.of();
        }

        List<TrackInfo> shuffled = new ArrayList<>(filteredCandidates);

        Collections.shuffle(shuffled);

        return shuffled.stream()
                .limit(count > 0 ? count : 1)
                .toList();
    }
}
