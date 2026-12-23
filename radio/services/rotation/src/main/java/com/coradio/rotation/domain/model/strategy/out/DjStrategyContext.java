package com.coradio.rotation.domain.model.strategy.out;

import com.coradio.rotation.domain.model.TrackAudioFeatures;

import java.util.List;

public record DjStrategyContext(
        CurrentDjStrategy currentStrategy,
        List<TrackAudioFeatures> recentTracks
) {
}
