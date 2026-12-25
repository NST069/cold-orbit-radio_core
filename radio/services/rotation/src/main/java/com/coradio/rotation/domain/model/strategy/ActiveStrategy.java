package com.coradio.rotation.domain.model.strategy;

import java.time.Instant;
import java.util.UUID;

public record ActiveStrategy(
        UUID id,
        String name,
        String description,
        int validForTracks,
        int assignedTracks,
        Instant startedAt,
        String filters
) {
}
