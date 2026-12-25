package com.coradio.rotation.domain.model.strategy.out;

import java.util.UUID;

public record DjStrategyRequest(
        UUID requestId,
        DjStrategyContext context
) {
}
