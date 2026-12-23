package com.coradio.rotation.domain.port.out.strategy;

import com.coradio.rotation.domain.model.TrackSelectionResult;
import com.coradio.rotation.domain.model.TrackInfo;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface TrackSelectionStrategy {

    TrackSelectionResult selectTracks(
            List<TrackInfo> candidates,
            TrackInfo referenceTrack,
            int count,
            Set<UUID> history
    );
}
