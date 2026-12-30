package com.coradio.rotation.domain.model.strategy.in;

import com.coradio.rotation.domain.model.strategy.DjStrategyFilters;

import java.util.UUID;

public record GeneratedDjStrategy(
        UUID strategyId,
        String name,
        String description,
        String mood,
        int validForTracks,
        DjStrategyFilters filters
) {
}
