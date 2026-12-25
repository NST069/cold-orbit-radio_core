package com.coradio.rotation.domain.model.strategy.in;

import java.util.UUID;

public record DjStrategyGeneratedEvent(
        UUID requestId,
        GeneratedDjStrategy strategy
) {
}
