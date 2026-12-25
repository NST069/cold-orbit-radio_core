package com.coradio.rotation.domain.model;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.SelectedTrack;
import java.util.List;

public record TrackSelectionResult(
        List<SelectedTrack> tracks,
        boolean requestNewStrategy,
        DjStrategy currentStrategy
) {
}
