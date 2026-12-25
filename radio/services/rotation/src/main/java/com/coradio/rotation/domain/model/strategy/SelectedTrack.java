package com.coradio.rotation.domain.model.strategy;

import com.coradio.rotation.domain.model.TrackInfo;

import java.util.UUID;

public record SelectedTrack(
        TrackInfo track,
        UUID strategyId
) {
}
