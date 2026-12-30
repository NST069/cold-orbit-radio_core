package com.coradio.rotation.domain.model.strategy;

import java.time.Instant;
import java.util.UUID;

public record DjStrategy(
        UUID id,
        String name,
        String description,
        String mood,
        int validForTracks,
        int tracksRemaining,
        DjStrategyFilters filters,
        Instant startedAt,
        Instant createdAt
) {
}
