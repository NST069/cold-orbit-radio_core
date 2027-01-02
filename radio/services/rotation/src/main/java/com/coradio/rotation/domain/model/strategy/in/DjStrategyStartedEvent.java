package com.coradio.rotation.domain.model.strategy.in;

import java.time.Instant;
import java.util.UUID;

public record DjStrategyStartedEvent(
        UUID requestId,
        UUID strategyId,
        Instant startedAt,
        TrackInfoSnapshot track
) {
}
