package com.coradio.rotation.infrastructure.out.dj;

import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.domain.port.out.dj.TrackSelectionStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        prefix = "rotation.selection",
        name = "strategy",
        havingValue = "random"
)
@RequiredArgsConstructor
public class RandomTrackSelectionStrategy implements TrackSelectionStrategy {

    private final RandomTrackSelection randomTrackSelection;

    @Override
    public List<TrackInfo> selectTracks(List<TrackInfo> candidates, TrackInfo referenceTrack, int count, Set<UUID> history) {

        return randomTrackSelection.randomSelect(candidates, count, history);
    }
}
